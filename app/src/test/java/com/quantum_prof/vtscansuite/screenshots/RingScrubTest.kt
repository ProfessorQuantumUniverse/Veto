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
    private val clear = ballots.indexOfFirst { it.vote == Vote.UNDETECTED }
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
    fun touch_showsTheEngine_andTheVerdictReturns() {
        open()
        ring.performTouchInput { down(seat(veto)) }
        compose.mainClock.advanceTimeBy(300)
        assertEquals("${ballots[veto].engine}: Android.Riskware.Demo", spoken())
        capture("scrub-veto")
        ring.performTouchInput { moveTo(seat(clear)) }
        assertEquals("${ballots[clear].engine}: Found nothing", spoken())
        ring.performTouchInput { up() }
        compose.mainClock.advanceTimeBy(1_500)
        assertEquals("3 vetoes", spoken())
    }

    @Test
    fun touch_inPlainWords() {
        open(Wording.DETECTION, dark = true)
        ring.performTouchInput { down(seat(clear)) }
        compose.mainClock.advanceTimeBy(300)
        capture("scrub-clear-detection")
        assertEquals("${ballots[clear].engine}: Undetected", spoken())
        ring.performTouchInput { up() }
    }

    /** Von allen vier Seiten, in alle vier Richtungen, schnell und langsam: nie scrollt die Seite. */
    @Test
    fun dragFromTheBand_neverScrolls() {
        open()
        val top = heroTop()
        val quarter = ballots.size / 4
        for (side in 0..3) for (way in listOf(Offset(0f, -1f), Offset(0f, 1f), Offset(-1f, 0f), Offset(1f, 0f))) {
            for ((steps, wait) in listOf(3 to 8L, 40 to 25L)) {
                val from = side * quarter
                ring.performTouchInput {
                    down(seat(from))
                    repeat(steps) { moveBy(way * (width * 0.9f / steps), wait) }
                }
                compose.mainClock.advanceTimeBy(200)
                val case = "side $side, way $way, $steps steps"
                assertEquals(case, top, heroTop(), 0.5f)
                assert(spoken() != "3 vetoes") { case }
                ring.performTouchInput { up() }
                compose.mainClock.advanceTimeBy(1_500)
                assertEquals(case, top, heroTop(), 0.5f)
                assertEquals(case, "3 vetoes", spoken())
            }
        }
    }

    @Test
    fun drag_followsTheFinger_allTheWayRound() {
        open()
        ring.performTouchInput { down(seat(0)) }
        ballots.indices.forEach { index ->
            ring.performTouchInput { moveTo(seat(index)) }
            assert(spoken().startsWith("${ballots[index].engine}: ")) { "$index ${spoken()}" }
        }
        ring.performTouchInput { up() }
    }

    @Test
    fun dragFromTheCenter_scrolls() = scrollsFrom { center }

    @Test
    fun dragFromOutsideTheRing_scrolls() = scrollsFrom { Offset(width * 0.03f, height * 0.97f) }

    private fun scrollsFrom(start: TouchInjectionScope.() -> Offset) {
        open()
        val top = heroTop()
        ring.performTouchInput {
            down(start())
            repeat(10) { moveBy(Offset(0f, -30f), 16) }
        }
        compose.mainClock.advanceTimeBy(50)
        assert(heroTop() < top - 50) { "$top -> ${heroTop()}" }
        ring.performTouchInput { up() }
    }

    private fun heroTop() = ring.fetchSemanticsNode().positionInRoot.y

    @Test
    fun tapOnAVeto_goesToItsRow() {
        open()
        ring.performTouchInput { down(seat(veto)); advanceEventTime(40); up() }
        compose.waitForIdle()
        compose.onNodeWithText(ballots[veto].engine).assertIsDisplayed()
    }

    @Test
    fun tapOnAVeto_behindShowAll_goesToItsRow() {
        val many = DemoReports.fortyVetoes.data.attributes
        val seats = ballotsOf(many.lastAnalysisResults.values, many.lastAnalysisStats)
        val last = seats.indexOfLast { it.vote == Vote.VETO }
        show { ResultsScreen(DemoReports.fortyVetoes, isSaved = false, onToggleSave = {}, onBackClick = {}) }
        compose.onNodeWithText(seats[last].engine).assertDoesNotExist()
        ring.performSemanticsAction(SemanticsActions.SetProgress) { it(last + 1f) }
        ring.performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText(seats[last].engine).assertIsDisplayed()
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
        compose.onNodeWithText("Slide along the ring to meet the engines").assertExists()
        assertEquals(1, hints)
    }

    @Test
    fun withoutNames_thereIsNothingToScrub() {
        val totals = DemoReports.clean.let { it.copy(data = it.data.copy(attributes = it.data.attributes.copy(lastAnalysisResults = emptyMap()))) }
        show { ResultsScreen(totals, isSaved = false, onToggleSave = {}, onBackClick = {}, showRingHint = true) }
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)).assertDoesNotExist()
        compose.onNodeWithText("Slide along the ring to meet the engines").assertDoesNotExist()
    }

    private fun spoken() = ring.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
}
