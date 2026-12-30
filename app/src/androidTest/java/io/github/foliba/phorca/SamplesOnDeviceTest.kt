package io.github.foliba.phorca

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.foliba.phorca.ui.AppViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import org.junit.runner.RunWith

/** + → Samples → 3DBenchy loads the copy bundled in the APK (no network needed). */
@RunWith(AndroidJUnit4::class)
class SamplesOnDeviceTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val timeout: Timeout = Timeout.seconds(120)

    @Test
    fun benchyLoadsFromTheApp() {
        lateinit var vm: AppViewModel
        rule.activityRule.scenario.onActivity { vm = ViewModelProvider(it)[AppViewModel::class.java] }
        rule.runOnUiThread { vm.clearPlate(); vm.addBenchy() }
        rule.waitUntil(30_000) { vm.objects.value.any { it.name == "3DBenchy" } }
        val boat = vm.objects.value.first { it.name == "3DBenchy" }
        assertEquals(220216, boat.mesh.triangleCount)
        assertEquals(48.0, boat.size.z, 0.1)
        rule.runOnUiThread { vm.clearPlate() }
    }
}
