package com.quantum_prof.vtscansuite.screenshots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.DemoReports
import com.quantum_prof.vtscansuite.ui.components.votering.MiniVoteRing
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
import com.quantum_prof.vtscansuite.ui.dashboard.HomeScreen
import com.quantum_prof.vtscansuite.ui.dashboard.SettingsScreen
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

class ComponentScreenshotTest : ScreenshotTest() {

    private fun miniRings(dark: Boolean) {
        show(dark) {
            Column(Modifier.width(300.dp).padding(16.dp), Arrangement.spacedBy(12.dp)) {
                DemoReports.all.forEach { (name, report) ->
                    val a = report.data.attributes
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                        MiniVoteRing(ballotsOf(a.lastAnalysisResults.values, a.lastAnalysisStats))
                        Text(name)
                    }
                }
            }
        }
        capture("mini-rings-${if (dark) "dark" else "light"}")
    }

    @Test @Config(qualifiers = "w320dp-h480dp-xxhdpi") fun mini_light() = miniRings(false)
    @Test @Config(qualifiers = "w320dp-h480dp-xxhdpi") fun mini_dark() = miniRings(true)

    private fun home(dark: Boolean) {
        show(dark) {
            HomeScreen(
                apiKeySaved = true, clipboardUrl = null, savedCount = 3, onScanClipboard = {},
                onNavigateTo = {}, showColorNotice = true
            )
        }
        capture("home-color-notice-${if (dark) "dark" else "light"}")
    }

    @Test fun home_light() = home(false)
    @Test fun home_dark() = home(true)

    // ---- Verhalten ----

    @Test
    fun settings_switchIsReportedOnce() {
        val changes = mutableListOf<Boolean>()
        show {
            SettingsScreen(
                apiKeySaved = true, onSaveApiKey = {}, showHelp = true, onSetShowHelp = {},
                onSetWallpaperColors = { changes += it }
            )
        }
        compose.onNodeWithText("Use wallpaper colors").performScrollTo()
        capture("settings-wallpaper-colors")
        compose.onNodeWithText("Use wallpaper colors").performClick()
        assertEquals(listOf(true), changes)
    }
}
