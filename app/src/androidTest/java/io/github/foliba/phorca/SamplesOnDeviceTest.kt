package io.github.foliba.phorca

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.foliba.phorca.ui.AppViewModel
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import org.junit.runner.RunWith
import java.io.File

/**
 * + → Samples → 3DBenchy: downloaded once (here from a local server standing in for the repository), checked
 * against its SHA-256 and kept, so the second time needs no network; a damaged download is rejected.
 */
@RunWith(AndroidJUnit4::class)
class SamplesOnDeviceTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val timeout: Timeout = Timeout.seconds(120)

    /** A 10 mm tetrahedron as ASCII STL. */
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
    """.trimIndent().toByteArray()

    private fun sha256(b: ByteArray) = java.security.MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    @Test
    fun benchyIsDownloadedOnceAndKept() {
        lateinit var vm: AppViewModel
        rule.activityRule.scenario.onActivity { vm = ViewModelProvider(it)[AppViewModel::class.java] }
        val cached = File(rule.activity.filesDir, "samples/3DBenchy.stl").apply { delete() }
        val server = MockWebServer()
        server.enqueue(MockResponse().setBody(Buffer().write(stl)))
        server.start()
        val original = vm.benchySource
        try {
            vm.benchySource = server.url("/samples/3DBenchy.stl").toString() to sha256(stl)
            rule.runOnUiThread { vm.clearPlate(); vm.addBenchy() }
            rule.waitUntil(30_000) { vm.objects.value.any { it.name == "3DBenchy" } }
            assertEquals(10.0, vm.objects.value.first { it.name == "3DBenchy" }.size.z, 1e-6)
            assertTrue("kept on the device", cached.exists())
            assertEquals(1, server.requestCount)

            // second time: from the device, no request
            rule.runOnUiThread { vm.clearPlate(); vm.addBenchy() }
            rule.waitUntil(30_000) { vm.objects.value.any { it.name == "3DBenchy" } }
            assertEquals(1, server.requestCount)

            // a download that doesn't match the checksum is rejected and not kept
            cached.delete()
            server.enqueue(MockResponse().setBody("solid broken\nendsolid broken\n"))
            rule.runOnUiThread { vm.clearPlate(); vm.addBenchy() }
            rule.waitUntil(30_000) { server.requestCount == 2 }
            Thread.sleep(1000)
            assertTrue(vm.objects.value.none { it.name == "3DBenchy" })
            assertTrue(!cached.exists())
        } finally {
            vm.benchySource = original
            rule.runOnUiThread { vm.clearPlate() }
            server.shutdown()
        }
    }
}
