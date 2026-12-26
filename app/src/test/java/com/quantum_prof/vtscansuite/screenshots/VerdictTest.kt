package com.quantum_prof.vtscansuite.screenshots

import com.quantum_prof.vtscansuite.DemoReports
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.ui.components.votering.RingTimeline
import com.quantum_prof.vtscansuite.ui.components.votering.VoteTally
import com.quantum_prof.vtscansuite.ui.components.votering.toTally
import com.quantum_prof.vtscansuite.ui.results.VerdictReveal
import com.quantum_prof.vtscansuite.ui.results.rememberVerdictReveal
import com.quantum_prof.vtscansuite.ui.wording.Wording
import com.quantum_prof.vtscansuite.ui.wording.Words
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.RuntimeEnvironment

/** Was das Urteil sagt und wann es verkündet wird. */
class VerdictTest : ScreenshotTest() {

    private fun textOf(report: FileReportResponse, wording: Wording = Wording.VETO) =
        Words(RuntimeEnvironment.getApplication().resources, wording).verdict(report.data.attributes.lastAnalysisStats.toTally())

    @Test
    fun texts_followTheDesign() {
        fun sentence(report: FileReportResponse) = textOf(report).let { listOfNotNull(it.title, it.headline, it.detail) }
        assertEquals(listOf("No vetoes", "67 engines had no objection."), sentence(DemoReports.clean))
        assertEquals(
            listOf("One veto", "66 of 67 engines had no objection.", "This can be a false alarm."),
            sentence(DemoReports.oneVeto)
        )
        assertEquals(
            listOf("3 vetoes", "Best not to open this.", "63 of 67 engines had no objection."),
            sentence(DemoReports.threeVetoes)
        )
        assertEquals("2 engines found something suspicious.", textOf(DemoReports.onlyDoubts).headline)
        assertEquals("1 engine found something suspicious.", textOf(DemoReports.report(doubts = 1)).headline)
        assertEquals(listOf("No votes yet", "VirusTotal has no results for this."), sentence(DemoReports.unknown))
    }

    @Test
    fun plainTexts_stateTheNumbers() {
        fun sentence(report: FileReportResponse) =
            textOf(report, Wording.DETECTION).let { listOfNotNull(it.title, it.headline, it.detail) }
        assertEquals(listOf("No detections", "0 of 67 engines flagged this."), sentence(DemoReports.clean))
        assertEquals(
            listOf("1 detection", "1 of 67 engines flagged this as malicious.", "This can be a false positive."),
            sentence(DemoReports.oneVeto)
        )
        assertEquals(
            listOf(
                "3 detections", "3 of 67 engines flagged this as malicious.",
                "1 of 67 engines flagged this as suspicious."
            ),
            sentence(DemoReports.threeVetoes)
        )
        assertEquals(
            listOf("2 suspicious", "2 of 67 engines flagged this as suspicious."),
            sentence(DemoReports.onlyDoubts)
        )
    }

    @Test
    fun texts_neverPromiseSafety_norRepeatThemselves() = Wording.entries.forEach { wording ->
        DemoReports.all.forEach { (name, report) ->
            val text = textOf(report, wording)
            val all = "${text.title} ${text.headline} ${text.detail}".lowercase()
            assertFalse(name, "safe" in all || "100%" in all || "threat" in all || "clean" in all)
            assertFalse(name, text.headline.startsWith(text.title))
        }
    }

    private lateinit var reveal: VerdictReveal

    private fun announce(animate: Boolean, ready: Boolean = true, tally: VoteTally = DemoReports.threeVetoes.data.attributes.lastAnalysisStats.toTally()) {
        compose.mainClock.autoAdvance = false
        show { reveal = rememberVerdictReveal(animate, ready, tally) }
    }

    @Test
    fun newScan_isAnnouncedOnceAndEnds() {
        announce(animate = true)
        assertTrue(reveal.isRunning && reveal.isNew)
        compose.mainClock.advanceTimeBy(600)
        assertEquals(0f, reveal.verdict(), 0f)
        compose.mainClock.advanceTimeBy(900)
        assertFalse(reveal.isRunning)
    }

    @Test
    fun announcement_waitsForTheScreen() {
        announce(animate = true, ready = false)
        compose.mainClock.advanceTimeBy(3000)
        assertEquals(0f, reveal.time(), 0f)
    }

    @Test
    fun tap_skipsToTheEnd() {
        announce(animate = true)
        compose.mainClock.advanceTimeBy(300)
        reveal.skip()
        assertEquals(RingTimeline.END, reveal.time(), 0f)
        compose.mainClock.advanceTimeBy(500)
        assertEquals(RingTimeline.END, reveal.time(), 0f)
    }

    @Test
    fun savedReport_isThereAtOnce() {
        announce(animate = false)
        assertFalse(reveal.isRunning || reveal.isNew)
    }

    @Test
    fun withoutVotes_thereIsNothingToAnnounce() {
        announce(animate = true, tally = DemoReports.unknown.data.attributes.lastAnalysisStats.toTally())
        assertFalse(reveal.isRunning || reveal.isNew)
    }
}
