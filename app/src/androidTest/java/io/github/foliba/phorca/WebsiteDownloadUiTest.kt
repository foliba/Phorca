package io.github.foliba.phorca

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.foliba.phorca.core.models.RemoteModel
import io.github.foliba.phorca.ui.AppViewModel
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import org.junit.runner.RunWith

/**
 * The website page inside the app (shown when Printables asks for a human check): a download started on the page
 * is imported with the page's cookies. A local server stands in for Printables: its page sets a cookie and starts
 * a download, which it only serves with that cookie.
 */
@RunWith(AndroidJUnit4::class)
class WebsiteDownloadUiTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val timeout: Timeout = Timeout.seconds(120)

    private val stl = """
        solid t
        facet normal 0 0 -1
         outer loop
          vertex 0 0 0
          vertex 0 10 0
          vertex 10 0 0
         endloop
        endfacet
        facet normal 0 -1 0
         outer loop
          vertex 0 0 0
          vertex 10 0 0
          vertex 0 0 10
         endloop
        endfacet
        facet normal -1 0 0
         outer loop
          vertex 0 0 0
          vertex 0 0 10
          vertex 0 10 0
         endloop
        endfacet
        facet normal 1 1 1
         outer loop
          vertex 10 0 0
          vertex 0 10 0
          vertex 0 0 10
         endloop
        endfacet
        endsolid t
    """.trimIndent()

    @Test
    fun downloadOnThePageIsImported() {
        lateinit var vm: AppViewModel
        rule.activityRule.scenario.onActivity { vm = ViewModelProvider(it)[AppViewModel::class.java] }
        val server = MockWebServer()
        val seen = java.util.concurrent.CopyOnWriteArrayList<String>()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.path.also { seen.add("$it cookie=${request.getHeader("Cookie")}") }) {
                // the "human check" sets a cookie, then the page starts the download
                "/model/1-tetra/files" -> MockResponse().setHeader("Content-Type", "text/html")
                    .setBody("<html><body><script>document.cookie='cf_clearance=ok; path=/'; location.href='/download/tetra.stl';</script></body></html>")
                "/download/tetra.stl" ->
                    if (request.getHeader("Cookie")?.contains("cf_clearance=ok") == true) {
                        MockResponse().setHeader("Content-Type", "application/octet-stream")
                            .setHeader("Content-Disposition", "attachment; filename=\"tetra.stl\"").setBody(stl)
                    } else MockResponse().setResponseCode(403)
                else -> MockResponse().setResponseCode(404)
            }
        }
        server.start()
        try {
            val base = server.url("/").toString().trimEnd('/')
            val model = RemoteModel("Printables", "1", "Tetra", "tester", "CC0", "$base/model/1-tetra", emptyList(), emptyList())
            rule.runOnUiThread { vm.clearPlate(); vm.openWebsitePage(model, "$base/model/1-tetra/files") }
            rule.onNodeWithTag("websitePage").assertIsDisplayed()
            try {
                rule.waitUntil(30_000) { vm.remote.value == null && (vm.pending.value != null || vm.objects.value.isNotEmpty()) }
            } catch (e: androidx.compose.ui.test.ComposeTimeoutException) {
                throw AssertionError("not imported: state ${vm.remote.value}, requests $seen", e)
            }
            rule.waitUntil(10_000) { vm.objects.value.any { it.name == "tetra" } }
            assertEquals(10.0, vm.objects.value.first { it.name == "tetra" }.size.z, 1e-6)
            assertTrue("the download was fetched with the page's cookie: $seen", seen.any { it.startsWith("/download/tetra.stl cookie=") && "cf_clearance=ok" in it })
        } finally {
            rule.runOnUiThread { vm.closeRemote(); vm.clearPlate() }
            server.shutdown()
        }
    }
}
