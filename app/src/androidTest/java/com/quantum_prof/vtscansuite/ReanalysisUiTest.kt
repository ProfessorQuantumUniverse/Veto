package com.quantum_prof.vtscansuite

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.quantum_prof.vtscansuite.data.model.AnalysisStats
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.ReportAttributes
import com.quantum_prof.vtscansuite.data.model.ReportData
import com.quantum_prof.vtscansuite.scan.ReanalysisFailure
import com.quantum_prof.vtscansuite.scan.ReanalysisState
import com.quantum_prof.vtscansuite.ui.results.ReanalysisUi
import com.quantum_prof.vtscansuite.ui.results.ResultsScreen
import com.quantum_prof.vtscansuite.ui.theme.VTExpressTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Renders the real results screen with mocked reanalysis states on a device or emulator, in the
 * app's current language. No network and no API key: the states are set directly. Screenshots
 * land in the app's external files directory (`reanalysis-*.png`) for review.
 */
@RunWith(AndroidJUnit4::class)
class ReanalysisUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)

    private val report = FileReportResponse(
        ReportData(
            id = "275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f",
            type = "file",
            attributes = ReportAttributes(lastAnalysisStats = AnalysisStats(harmless = 60, undetected = 10))
        )
    )

    private fun show(state: ReanalysisState?, onRequest: () -> Unit = {}) {
        compose.setContent {
            VTExpressTheme {
                ResultsScreen(
                    report = report, isSaved = false, onToggleSave = {}, onBackClick = {}, showHelp = false,
                    reanalysis = ReanalysisUi(state = state, onRequest = onRequest, onDismiss = {})
                )
            }
        }
    }

    private fun scrollTo(text: String) {
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText(text, substring = true))
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        // Bild des echten Bildschirms, mit Dialogfenstern; ein Compose-Abbild zeigte nur ein Fenster.
        Thread.sleep(400)
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val lang = context.resources.configuration.locales[0].language
        val file = File(context.getExternalFilesDir(null), "reanalysis-$lang-$name.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun idleShowsTheActionAndAsksBeforeRequesting() {
        var requests = 0
        show(null) { requests++ }
        scrollTo(s(R.string.reanalysis_action))
        compose.onNodeWithText(s(R.string.reanalysis_action)).assertIsEnabled().performClick()
        compose.onNodeWithText(s(R.string.reanalysis_confirm_title)).assertExists()
        shot("1-confirm")
        compose.onNodeWithText(s(R.string.reanalysis_confirm)).performClick()
        compose.waitForIdle()
        assertEquals(1, requests)
    }

    @Test
    fun acceptedIsShownAsNotFinishedAndBlocksAnotherRequest() {
        show(ReanalysisState.Accepted(report.data.id, "an-1"))
        scrollTo(s(R.string.reanalysis_in_progress))
        compose.onNodeWithText(s(R.string.reanalysis_waiting_title)).assertExists()
        compose.onNodeWithText(s(R.string.reanalysis_in_progress)).assertIsNotEnabled()
        shot("2-accepted")
    }

    @Test
    fun completedSaysTheReportIsNew() {
        show(ReanalysisState.Completed(report.data.id, report))
        scrollTo(s(R.string.reanalysis_done_body))
        compose.onNodeWithText(s(R.string.reanalysis_done_title)).assertExists()
        shot("3-completed")
    }

    @Test
    fun rateLimitShowsTheWaitAndARetry() {
        show(ReanalysisState.Failed(report.data.id, ReanalysisFailure.RATE_LIMITED, retryAfterSeconds = 30))
        scrollTo(s(R.string.reanalysis_retry))
        compose.onNodeWithText(s(R.string.reanalysis_failed_title)).assertExists()
        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.reanalysis_err_rate_wait, 30, 30L)).assertExists()
        shot("4-rate-limited")
    }

    @Test
    fun permissionErrorNamesTheCode() {
        show(ReanalysisState.Failed(report.data.id, ReanalysisFailure.AUTH, code = 403))
        scrollTo(s(R.string.reanalysis_err_auth, 403))
        compose.onNodeWithText(s(R.string.reanalysis_err_auth, 403)).assertExists()
        shot("5-auth")
    }

    @Test
    fun notFoundOffersNoRetry() {
        show(ReanalysisState.Failed(report.data.id, ReanalysisFailure.NOT_FOUND, code = 404))
        scrollTo(s(R.string.reanalysis_err_not_found))
        compose.onNodeWithText(s(R.string.reanalysis_retry)).assertDoesNotExist()
        shot("6-not-found")
    }

    @Test
    fun failureAfterAcceptanceSaysTheRequestWasAccepted() {
        show(ReanalysisState.Failed(report.data.id, ReanalysisFailure.BUDGET, accepted = true))
        scrollTo(s(R.string.reanalysis_check_failed_title))
        compose.onNodeWithText(s(R.string.reanalysis_check_failed_title)).assertExists()
        shot("7-accepted-then-failed")
    }

    @Test
    fun stillRunningAfterTheTimeout() {
        show(ReanalysisState.StillRunning(report.data.id, waitedMinutes = 5))
        scrollTo(s(R.string.reanalysis_still_running_title))
        compose.onNodeWithText(s(R.string.reanalysis_still_running_title)).assertExists()
        shot("8-still-running")
    }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test
    fun remoteOkOnTheFocusedActionOpensTheConfirmation() {
        // Remote input only exists on a TV, which starts outside touch mode. On phones and
        // tablets the device is in touch mode, where buttons cannot take focus, so the key would
        // have no target: the test is skipped there (reported as skipped, not as passed).
        val uiMode = context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK
        org.junit.Assume.assumeTrue(
            "remote control test runs on Android TV only",
            uiMode == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
        )
        show(null)
        scrollTo(s(R.string.reanalysis_action))
        val action = compose.onNodeWithText(s(R.string.reanalysis_action))
        action.requestFocus()
        action.performKeyInput { pressKey(androidx.compose.ui.input.key.Key.DirectionCenter) }
        compose.onNodeWithText(s(R.string.reanalysis_confirm_title)).assertExists()
    }

    @Test
    fun anotherItemRunningDisablesTheAction() {
        show(ReanalysisState.Accepted("some-other-item", "an-2"))
        scrollTo(s(R.string.reanalysis_other_running))
        compose.onNodeWithText(s(R.string.reanalysis_other_running)).assertIsNotEnabled()
    }
}
