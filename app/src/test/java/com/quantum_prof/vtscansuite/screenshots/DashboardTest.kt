package com.quantum_prof.vtscansuite.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.quantum_prof.vtscansuite.DemoApps
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.ui.dashboard.AppListState
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardScreen
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardState
import com.quantum_prof.vtscansuite.ui.dashboard.InstalledAppsScreen
import com.quantum_prof.vtscansuite.ui.dashboard.appRingOf
import com.quantum_prof.vtscansuite.ui.theme.BackgroundLight
import org.junit.Assert.assertEquals
import org.junit.Test

/** Die Kopfleiste über allen Seiten, der Weg nach oben und der Einstieg in den Sammellauf. */
class DashboardTest : ScreenshotTest() {
    private val apps = DemoApps.apps(399)
    private val records = DemoApps.records(apps, checked = 14, unknown = setOf(3), vetoes = setOf(8))
    private var starts = 0
    private var stops = 0

    private fun dashboard() = show {
        DashboardScreen(
            state = DashboardState.Idle, apiKeySaved = true, appList = AppListState.Ready(apps), appRecords = records,
            clipboardUrl = null, savedScans = emptyList(), onAppSelected = {}, onManualScan = {}, onCustomFileSelected = {},
            onSaveApiKey = {}, onOpenSavedScan = {}, onDeleteSavedScan = {}, onNavigateToResults = {}, onDismissError = {},
            showHelp = true, onSetShowHelp = {}
        )
    }

    private fun appList(
        known: Map<String, AppScanRecord> = records, bulkCheck: BulkCheckState = BulkCheckState.Idle, used: Int = 14
    ) = show {
        InstalledAppsScreen(
            appList = AppListState.Ready(apps), apiKeySaved = true, onAppSelected = {}, records = known,
            ring = appRingOf(apps, known), bulkCheck = bulkCheck, requestsUsedToday = used,
            onRequestBulkRun = { starts++ }, onCancelBulkCheck = { stops++ }
        )
    }

    private fun assertBarHasNoSurface() {
        val screen = compose.activity.window.decorView
        val pixels = Bitmap.createBitmap(screen.width, screen.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { screen.draw(Canvas(pixels)) }
        // Neben Titel und Symbolen, von ganz oben bis kurz vor die Unterkante der Leiste.
        for (y in listOf(4, 40, 100)) assertEquals("$y", BackgroundLight.toArgb(), pixels.getPixel(pixels.width / 4, y))
    }

    @Test
    fun bar_neverGetsASurface_andLeavesNothingBehind() {
        dashboard()
        assertBarHasNoSurface()
        compose.onNodeWithText("Apps").performClick()
        compose.waitForIdle()
        compose.onNode(hasScrollToNodeAction()).performTouchInput { swipeUp() }
        compose.waitForIdle()
        capture("bar-list-scrolled")
        assertBarHasNoSurface()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertBarHasNoSurface()
        capture("home-399-apps")
    }

    @Test
    fun backToTop_appearsOnlyFurtherDown_andLeadsThere() {
        appList()
        compose.onNodeWithContentDescription("Back to top").assertDoesNotExist()
        compose.onNode(hasScrollToNodeAction()).performScrollToIndex(300)
        compose.waitForIdle()
        capture("apps-back-to-top")
        compose.onNodeWithContentDescription("Back to top").assertIsDisplayed().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("14 of 399 apps checked").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back to top").assertDoesNotExist()
    }

    @Test
    fun backToTop_leavesTheLastAppFree() {
        appList()
        compose.onNode(hasScrollToNodeAction()).performScrollToIndex(403)
        compose.waitForIdle()
        val row = compose.onNodeWithText("demo.app398", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val button = compose.onNodeWithContentDescription("Back to top").fetchSemanticsNode().boundsInRoot
        assert(row.bottom <= button.top) { "$row $button" }
    }

    @Test
    fun checkButton_namesTheRealNumber() {
        appList()
        compose.onNodeWithText("Check 100 apps").assertIsDisplayed().performClick()
        assertEquals(1, starts)
    }

    @Test
    fun checkButton_neverPromisesMoreThanTheDayAllows() {
        appList(used = 470)
        compose.onNodeWithText("Check 30 apps").assertIsDisplayed()
    }

    @Test
    fun withoutRequests_itSaysWhy() {
        appList(used = 500)
        compose.onNodeWithText("Today\u2019s requests are used up. You can check more apps tomorrow.").assertIsDisplayed()
    }

    @Test
    fun everythingChecked_thereIsNoButton() {
        appList(DemoApps.records(apps, checked = 399))
        compose.onNodeWithText("Check 0 apps").assertDoesNotExist()
        compose.onNodeWithText("used up", substring = true).assertDoesNotExist()
    }

    @Test
    fun running_theSamePlaceShowsProgressAndStops() {
        appList(bulkCheck = BulkCheckState.Running(12, 100, "Demo App"))
        compose.onNodeWithText("Check 100 apps").assertDoesNotExist()
        compose.onNodeWithText("Checking 13 of 100").assertIsDisplayed()
        capture("apps-checking")
        compose.onNodeWithText("Stop").performClick()
        assertEquals(1, stops)
    }

    @Test
    fun home_asksBeforeItStarts() {
        dashboard()
        compose.onNodeWithText("Check 100 apps").performClick()
        compose.onNodeWithText("Check 100 apps?").assertIsDisplayed()
    }
}
