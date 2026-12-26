package com.quantum_prof.vtscansuite.screenshots

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.quantum_prof.vtscansuite.DemoReports
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
import com.quantum_prof.vtscansuite.ui.results.ResultsScreen
import com.quantum_prof.vtscansuite.ui.wording.Wording
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Den Ring abtasten, mit dem Finger und mit TalkBack. */
class RingScrubTest : ScreenshotTest() {
    private val report = DemoReports.threeVetoes
    private val ballots = report.data.attributes.let { ballotsOf(it.lastAnalysisResults.values, it.lastAnalysisStats) }
    private val veto = ballots.indexOfFirst { it.vote == Vote.VETO }
    private val clear = ballots.indexOfFirst { it.vote == Vote.CLEAR }
    private var hints = 0

    private fun open(wording: Wording = Wording.VETO, hint: Boolean = false, dark: Boolean = false) = show(dark, wording) {
        ResultsScreen(
            report, isSaved = false, onToggleSave = {}, onBackClick = {},
            showRingHint = hint, onRingHintShown = { hints++ }
        )
    }

    private val ring get() = compose.onNode(hasContentDescription("67 engines", substring = true))

    private fun TouchInjectionScope.seat(index: Int): Offset {
        val angle = (index + 0.5f) / ballots.size * 2 * PI.toFloat()
        val r = width / 2f * 0.83f
        return center + Offset(r * sin(angle), -r * cos(angle))
    }

    @Test
    fun hold_showsTheEngine_andTheVerdictReturns() {
        open()
        ring.performTouchInput { down(seat(veto)); advanceEventTime(250); move() }
        compose.mainClock.advanceTimeBy(300)
        assertEquals("${ballots[veto].engine}: Android.Riskware.Demo", spoken())
        capture("scrub-veto")
        ring.performTouchInput { moveTo(seat(clear)) }
        assertEquals("${ballots[clear].engine}: No objection", spoken())
        ring.performTouchInput { up() }
        compose.mainClock.advanceTimeBy(1_500)
        assertEquals("3 vetoes", spoken())
    }

    @Test
    fun hold_inPlainWords() {
        open(Wording.DETECTION, dark = true)
        ring.performTouchInput { down(seat(clear)); advanceEventTime(250); move() }
        compose.mainClock.advanceTimeBy(300)
        capture("scrub-clear-detection")
        assertEquals("${ballots[clear].engine}: Undetected", spoken())
        ring.performTouchInput { up() }
    }

    @Test
    fun quickSwipe_scrollsInstead() {
        open()
        compose.onNodeWithText("Best not to open this.").assertIsDisplayed()
        ring.performTouchInput {
            down(seat(18))
            repeat(10) { advanceEventTime(16); moveBy(Offset(0f, -120f)) }
            up()
        }
        compose.waitForIdle()
        compose.onNodeWithText("Best not to open this.").assertDoesNotExist()
    }

    @Test
    fun tapOnAVeto_goesToItsRow() {
        open()
        compose.onNodeWithText(ballots[veto].engine).assertDoesNotExist()
        ring.performTouchInput { down(seat(veto)); advanceEventTime(40); up() }
        compose.waitForIdle()
        compose.onNodeWithText(ballots[veto].engine).assertIsDisplayed()
    }

    @Test
    fun talkBack_stepsThroughEveryEngine() {
        open()
        assertEquals("3 vetoes", spoken())
        ballots.indices.forEach { seat ->
            ring.performSemanticsAction(SemanticsActions.SetProgress) { it(seat + 1f) }
            assert(spoken().startsWith("${ballots[seat].engine}: ")) { spoken() }
        }
        ring.performSemanticsAction(SemanticsActions.SetProgress) { it(veto + 1f) }
        ring.performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText(ballots[veto].engine).assertIsDisplayed()
    }

    @Test
    fun hint_isShownOnce() {
        open(hint = true)
        compose.onNodeWithText("Hold the ring to meet the engines").assertExists()
        assertEquals(1, hints)
    }

    @Test
    fun withoutNames_thereIsNothingToScrub() {
        val totals = DemoReports.clean.let { it.copy(data = it.data.copy(attributes = it.data.attributes.copy(lastAnalysisResults = emptyMap()))) }
        show { ResultsScreen(totals, isSaved = false, onToggleSave = {}, onBackClick = {}, showRingHint = true) }
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)).assertDoesNotExist()
        compose.onNodeWithText("Hold the ring to meet the engines").assertDoesNotExist()
    }

    private fun spoken() = ring.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
}
