package com.quantum_prof.vtscansuite.screenshots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.scan.CancelStage
import com.quantum_prof.vtscansuite.scan.RateLimit
import com.quantum_prof.vtscansuite.ui.components.votering.ConsultLook
import com.quantum_prof.vtscansuite.ui.components.votering.ConsultRing
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardState
import com.quantum_prof.vtscansuite.ui.dashboard.ScanWindow
import com.quantum_prof.vtscansuite.ui.wording.Wording
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

internal const val NOW = 1_000_000L

/** Jeder Zustand zwischen Scan und Urteil. */
internal val scanStates: Map<String, DashboardState> = mapOf(
    "checking" to DashboardState.Loading(ScanPhase.CHECKING, null, NOW - 1_000, "demo.apk"),
    "uploading" to DashboardState.Loading(ScanPhase.UPLOADING, 0.43f, NOW - 9_000, "demo.apk"),
    "submitting" to DashboardState.Loading(ScanPhase.SUBMITTING, null, NOW - 2_000, "https://example.com"),
    "analyzing" to DashboardState.Loading(ScanPhase.ANALYZING, null, NOW - 84_000, "demo.apk"),
    "fetching" to DashboardState.Loading(ScanPhase.FETCHING, null, NOW - 99_000, "demo.apk"),
    "question" to DashboardState.UploadConsent("demo.apk", 18_400_000, isInstalledApp = true),
    "limit" to DashboardState.Error("", "demo.apk", RateLimit(NOW + 40_000, isDaily = false)),
    "limit-unknown" to DashboardState.Error("", "demo.apk", RateLimit(null, isDaily = false)),
    "limit-day" to DashboardState.Error("", "demo.apk", RateLimit(null, isDaily = true)),
    "error" to DashboardState.Error("Unable to resolve host. Nothing was uploaded.", "demo.apk"),
    "cancelled" to DashboardState.Cancelled("demo.apk", CancelStage.AFTER_UPLOAD)
)

class ScanWindowTest : ScreenshotTest() {
    private val calls = mutableListOf<String>()

    private fun window(state: DashboardState, dark: Boolean = false, wording: Wording = Wording.VETO, over: Boolean = false) {
        compose.mainClock.autoAdvance = false
        show(dark, wording) {
            ScanWindow(
                state, isOver = over, fixedNow = NOW,
                onRunInBackground = { calls += "background" }, onCancel = { calls += "cancel" },
                onRetry = { calls += "retry" }, onClose = { calls += "close" },
                onConfirmUpload = { calls += "confirm" }, onDeclineUpload = { calls += "decline" }
            )
        }
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun shot(key: String, dark: Boolean = false, wording: Wording = Wording.VETO) {
        window(scanStates.getValue(key), dark, wording)
        capture("scan-$key-${wording.name.lowercase()}")
    }

    @Test fun checking() = shot("checking")
    @Test fun checking_plain() = shot("checking", true, Wording.DETECTION)
    @Test fun uploading() = shot("uploading")
    @Test fun submitting() = shot("submitting", true)
    @Test fun analyzing() = shot("analyzing", true)
    @Test fun analyzing_plain() = shot("analyzing", false, Wording.DETECTION)
    @Test fun fetching() = shot("fetching")
    @Test fun fetching_plain() = shot("fetching", true, Wording.DETECTION)
    @Test fun question() = shot("question")
    @Test fun question_plain() = shot("question", true, Wording.DETECTION)
    @Test fun limit() = shot("limit")
    @Test fun limit_plain() = shot("limit", true, Wording.DETECTION)
    @Test fun limit_unknown() = shot("limit-unknown")
    @Test fun limit_day() = shot("limit-day")
    @Test fun limit_day_plain() = shot("limit-day", true, Wording.DETECTION)
    @Test fun error() = shot("error")
    @Test fun cancelled() = shot("cancelled", true)

    @Test @Config(qualifiers = SMALL_PHONE)
    fun question_small_largeText() {
        RuntimeEnvironment.setFontScale(2f)
        window(scanStates.getValue("question"))
        capture("scan-question-small-large-text")
    }

    /** Feste Augenblicke des Rings, damit auch die Bewegung im Bild steht. */
    @Test @Config(qualifiers = "w1160dp-h240dp-mdpi")
    fun ring_frames() {
        show {
            Row(Modifier.padding(12.dp), Arrangement.spacedBy(12.dp)) {
                listOf(
                    ConsultLook(light = 1f, clock = 700f),
                    ConsultLook(body = 1f, filled = 0.43f),
                    ConsultLook(body = 1f, breath = 1f, clock = 900f),
                    ConsultLook(opening = 1f),
                    ConsultLook(blocks = 1f, waited = 0.6f)
                ).forEach { ConsultRing(look = { it }) }
            }
        }
        capture("frames-consulting")
    }

    // ---- Verhalten ----

    @Test
    fun question_needsAnExplicitYes() {
        window(scanStates.getValue("question"))
        compose.onNodeWithText("Don’t upload").performScrollTo().performClick()
        compose.onNodeWithText("Upload and scan").performScrollTo().performClick()
        assertEquals(listOf("decline", "confirm"), calls)
    }

    @Test
    fun limit_retriesOnlyWhenARequestIsFree() {
        window(scanStates.getValue("limit"))
        compose.onNodeWithText("Next request in about 40 seconds.").assertExists()
        compose.onNodeWithText("Try again").assertIsNotEnabled()
    }

    @Test
    fun limit_ofTheDay_offersNoRetry() {
        window(scanStates.getValue("limit-day"))
        compose.onNodeWithText("Try again").assertDoesNotExist()
    }

    @Test
    fun error_canBeRetried() {
        window(scanStates.getValue("error"))
        compose.onNodeWithText("Try again").assertIsEnabled().performClick()
        assertEquals(listOf("retry"), calls)
    }

    @Test
    fun result_leavesTheRingEmpty() {
        window(scanStates.getValue("analyzing"), over = true)
        compose.onNodeWithText("waiting").assertDoesNotExist()
    }
}
