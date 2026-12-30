package io.github.foliba.phorca

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The AGPL notices, the generated library list and the licence texts are reachable from the app. */
@RunWith(AndroidJUnit4::class)
class AboutScreenUiTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun showsLicencesAndTexts() {
        rule.onNodeWithContentDescription("More").performClick()
        rule.onNodeWithText("About & licences").performClick()
        rule.onNodeWithText("ABSOLUTELY NO WARRANTY", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Licence").performClick()
        rule.waitUntil(5_000) {
            rule.onAllNodesWithTextSafe("GNU AFFERO GENERAL PUBLIC LICENSE")
        }
        rule.onNodeWithContentDescription("Back").performClick()
        // The list is lazy: rows below the fold only exist once scrolled into view. It is the only node that
        // scrolls to an index (the button row scrolls sideways too).
        // The generated library list must contain the real dependencies, e.g. JTS and OkHttp.
        // The list is read from assets in the background, so the first scrolls can find nothing yet. Retry here
        // rather than inside waitUntil: an action inside a waitUntil condition sometimes fails with
        // "multithreaded access to SnapshotStateObserver".
        var found: Throwable? = null
        for (attempt in 1..30) {
            found = runCatching {
                // from the top each time: an early search, before the list loaded, leaves it scrolled to the end
                rule.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
                rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("org.locationtech.jts:jts-core", substring = true))
            }.exceptionOrNull() ?: break
            Thread.sleep(500)
            rule.waitForIdle()
        }
        found?.let { throw AssertionError("JTS not in the library list after 15 s", it) }
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("com.squareup.okhttp3:okhttp ", substring = true))
        rule.onNodeWithText("com.squareup.okhttp3:okhttp ", substring = true).performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTextSafe("Apache License") }
    }

    private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onAllNodesWithTextSafe(text: String) =
        onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
}
