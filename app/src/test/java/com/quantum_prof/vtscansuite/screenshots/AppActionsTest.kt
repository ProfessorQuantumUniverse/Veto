package com.quantum_prof.vtscansuite.screenshots

import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.quantum_prof.vtscansuite.DemoApps
import com.quantum_prof.vtscansuite.DemoReports
import com.quantum_prof.vtscansuite.ui.components.AppActions
import com.quantum_prof.vtscansuite.ui.results.ResultsScreen
import com.quantum_prof.vtscansuite.ui.wording.Wording
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** Deinstallieren geht nur über Android, und bei höchstens einem Veto kommt erst das Nachsehen. */
class AppActionsTest : ScreenshotTest() {
    private val app = DemoApps.apps(1).first()
    private val context get() = ApplicationProvider.getApplicationContext<Application>()
    private val started: Intent? get() = shadowOf(context).nextStartedActivity ?: shadowOf(compose.activity).nextStartedActivity
    private fun top(text: String) = compose.onNodeWithText(text).getUnclippedBoundsInRoot().top

    @Test
    fun manyVetoes_uninstallFirst_throughAndroid() {
        show { AppActions(app, vetoes = 3, doubts = 1) }
        assertTrue(top("Uninstall") < top("App info"))
        compose.onNodeWithText("Uninstall").performClick()
        started!!.let {
            assertEquals(Intent.ACTION_DELETE, it.action)
            assertEquals("package:${app.packageName}", it.dataString)
        }
    }

    @Test
    fun oneVeto_appInfoFirst() {
        show { AppActions(app, vetoes = 1, doubts = 0) }
        assertTrue(top("App info") < top("Uninstall"))
        compose.onNodeWithText("App info").performClick()
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, started!!.action)
    }

    @Test
    fun systemApp_onlyAppInfo() {
        show { AppActions(app.copy(isSystem = true), vetoes = 3, doubts = 0) }
        compose.onNodeWithText("App info").assertIsDisplayed()
        compose.onNodeWithText("Uninstall").assertDoesNotExist()
    }

    @Test
    fun nothingRaised_orVetoItself_offersNothing() {
        show {
            AppActions(app, vetoes = 0, doubts = 0)
            AppActions(app.copy(packageName = compose.activity.packageName), vetoes = 3, doubts = 0)
        }
        compose.onNodeWithText("Uninstall").assertDoesNotExist()
        compose.onNodeWithText("App info").assertDoesNotExist()
    }

    private fun report(name: String, wording: Wording, dark: Boolean) {
        show(dark, wording) {
            ResultsScreen(DemoReports.all.getValue(name), isSaved = false, onToggleSave = {}, onBackClick = {}, installedApp = app)
        }
        compose.onNodeWithText("Uninstall").assertExists()
        capture("report-installed-$name-${wording.name.lowercase()}")
    }

    @Test fun report_threeVetoes() = report("3-vetoes", Wording.VETO, dark = false)
    @Test fun report_oneVeto_plain() = report("1-veto", Wording.DETECTION, dark = true)
}
