package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.AnalysisStats
import com.quantum_prof.vtscansuite.data.model.EngineResult
import com.quantum_prof.vtscansuite.ui.components.votering.OPEN_SEATS
import com.quantum_prof.vtscansuite.ui.components.votering.RingArc
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.Vote.ABSTAINED
import com.quantum_prof.vtscansuite.ui.components.votering.Vote.CLEAR
import com.quantum_prof.vtscansuite.ui.components.votering.Vote.DOUBT
import com.quantum_prof.vtscansuite.ui.components.votering.Vote.UNDETECTED
import com.quantum_prof.vtscansuite.ui.components.votering.Vote.VETO
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
import com.quantum_prof.vtscansuite.ui.components.votering.barWidths
import com.quantum_prof.vtscansuite.ui.components.votering.condense
import com.quantum_prof.vtscansuite.ui.components.votering.miniArcs
import com.quantum_prof.vtscansuite.ui.components.votering.tallyOf
import com.quantum_prof.vtscansuite.ui.components.votering.toTally
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoteRingModelTest {

    // ---- Stimmen und Reihenfolge ----

    @Test
    fun `every category maps to a vote and unknown ones never count as clear`() {
        assertEquals(VETO, Vote.of("malicious"))
        assertEquals(DOUBT, Vote.of("suspicious"))
        assertEquals(CLEAR, Vote.of("harmless"))
        assertEquals(UNDETECTED, Vote.of("undetected"))
        listOf("type-unsupported", "timeout", "confirmed-timeout", "failure", "something-new").forEach {
            assertEquals(it, ABSTAINED, Vote.of(it))
        }
    }

    @Test
    fun `ballots are sorted by engine regardless of case and verdict`() {
        val results = listOf(
            EngineResult("Zillya", "malicious"), EngineResult("eScan", "undetected"),
            EngineResult("ESET-NOD32", "harmless"), EngineResult("Avast", "suspicious")
        )
        val ballots = ballotsOf(results, AnalysisStats(harmless = 1, malicious = 1, suspicious = 1, undetected = 1))
        assertEquals(listOf("Avast", "eScan", "ESET-NOD32", "Zillya"), ballots.map { it.engine })
        assertEquals(listOf(DOUBT, UNDETECTED, CLEAR, VETO), ballots.map { it.vote })
    }

    @Test
    fun `an engine keeps its seat when only verdicts change`() {
        fun seats(r: com.quantum_prof.vtscansuite.data.model.FileReportResponse) = r.data.attributes.let { a ->
            ballotsOf(a.lastAnalysisResults.values, a.lastAnalysisStats).map { it.engine }
        }
        assertEquals(seats(DemoReports.clean), seats(DemoReports.fortyVetoes))
    }

    @Test
    fun `total ignores abstentions like AnalysisStats does`() {
        val stats = AnalysisStats(3, 2, 1, 60, 4, 1, 1, 1)
        assertEquals(stats.total, stats.toTally().total)
        assertEquals(7, stats.toTally().abstained)
    }

    @Test
    fun `ring falls back to the totals when single results are missing or disagree`() {
        val stats = AnalysisStats(malicious = 2, undetected = 5, timeout = 1)
        val missing = ballotsOf(emptyList(), stats)
        val disagreeing = ballotsOf(listOf(EngineResult("Avast", "undetected")), stats)
        assertEquals(stats.toTally(), tallyOf(missing.map { it.vote }))
        assertEquals(missing, disagreeing)
    }

    @Test
    fun `an unknown item has only open seats`() {
        val ballots = ballotsOf(emptyList(), AnalysisStats())
        assertEquals(OPEN_SEATS, ballots.size)
        assertTrue(ballots.all { it.vote == Vote.OPEN })
    }

    @Test
    fun `harmless and undetected look different but count the same`() {
        val stats = AnalysisStats(harmless = 58, malicious = 1, undetected = 34)
        val votes = ballotsOf(emptyList(), stats).map { it.vote }
        assertEquals(58, votes.count { it == CLEAR })
        assertEquals(34, votes.count { it == UNDETECTED })
        assertEquals(92, tallyOf(votes).clear)
    }

    @Test
    fun `saved rings can be read back, also those from before undetected had a letter`() {
        val votes = Vote.entries.toList()
        assertEquals(votes, Vote.from(Vote.lettersOf(votes)))
        assertEquals(listOf(CLEAR, VETO, DOUBT, ABSTAINED, Vote.OPEN), Vote.from("CVDAO"))
        assertEquals(null, Vote.from("CX"))
    }

    // ---- Balken ----

    @Test
    fun `the bar shows shares but never hides a single vote`() {
        val widths = barWidths(listOf(1, 58, 34, 2), 300f, 5f)
        assertEquals(300f, widths.sum(), 0.01f)
        assertEquals(5f, widths[0], 0.01f)
        assertEquals(58 / 34f, widths[1] / widths[2], 0.05f)
        assertEquals(listOf(100f), barWidths(listOf(3), 100f, 5f))
        assertEquals(listOf(5f, 5f), barWidths(listOf(1, 1), 10f, 5f))
    }

    // ---- Mini-Ring ----

    private fun votes(size: Int, vararg raised: Pair<Int, Vote>) =
        List(size) { i -> raised.firstOrNull { it.first == i }?.second ?: CLEAR }

    private fun assertArc(start: Float, sweep: Float, vote: Vote, arc: RingArc) {
        assertEquals(vote, arc.vote)
        assertEquals(start, arc.start, 0.05f)
        assertEquals(sweep, arc.sweep, 0.05f)
    }

    @Test
    fun `clear votes and abstentions leave the mini ring smooth`() {
        assertTrue(miniArcs(List(70) { if (it % 3 == 0) ABSTAINED else CLEAR }, 10f).isEmpty())
        assertTrue(miniArcs(emptyList(), 10f).isEmpty())
    }

    @Test
    fun `few vetoes keep one seat each, never narrower than the minimum`() {
        val arcs = miniArcs(votes(72, 10 to VETO, 30 to VETO, 50 to VETO), 10f)
        assertEquals(3, arcs.size)
        arcs.forEach { assertArc(it.start, 10f, VETO, it) }
        assertArc(50f, 10f, VETO, arcs[0])
    }

    @Test
    fun `neighbours merge into one arc, also across twelve o'clock`() {
        assertArc(50f, 20f, VETO, miniArcs(votes(72, 10 to VETO, 12 to VETO), 10f).single())
        assertArc(350f, 20f, VETO, miniArcs(votes(72, 71 to VETO, 0 to VETO), 10f).single())
    }

    @Test
    fun `a veto wins over a doubt in the same seat`() {
        val arcs = miniArcs(votes(72, 10 to DOUBT, 11 to VETO, 40 to DOUBT), 10f)
        assertEquals(listOf(VETO, DOUBT), arcs.map { it.vote })
    }

    @Test
    fun `unanimous vetoes close the ring`() {
        assertEquals(listOf(RingArc(0f, 360f, VETO)), miniArcs(List(5) { VETO }, 10f))
        assertEquals(listOf(RingArc(0f, 360f, VETO)), miniArcs(List(72) { VETO }, 10f))
    }

    @Test
    fun `forty of seventy-two stay close to their share and leave visible gaps`() {
        val a = DemoReports.fortyVetoes.data.attributes
        val arcs = miniArcs(ballotsOf(a.lastAnalysisResults.values, a.lastAnalysisStats).map { it.vote }, 9f)
        val share = arcs.filter { it.vote == VETO }.sumOf { it.sweep.toDouble() } / 360
        assertEquals(40 / 72.0, share, 0.05)
        assertTrue(arcs.count { it.vote == VETO } in 5..12)
    }

    @Test
    fun `arcs never overlap for any demo report`() {
        DemoReports.all.forEach { (name, report) ->
            val a = report.data.attributes
            val arcs = miniArcs(ballotsOf(a.lastAnalysisResults.values, a.lastAnalysisStats).map { it.vote }, 9f)
            arcs.zipWithNext { x, y -> assertTrue(name, x.end <= y.start + 0.05f) }
            if (arcs.size > 1) assertTrue(name, arcs.last().end - 360f <= arcs.first().start + 0.05f)
        }
    }

    // ---- Zusammenfassen ----

    @Test
    fun `condensing keeps the proportions and a lone veto`() {
        val votes = List(200) { if (it == 77) VETO else if (it < 100) CLEAR else Vote.OPEN }
        val seats = condense(votes, 72)
        assertEquals(72, seats.size)
        assertEquals(1, seats.count { it == VETO })
        assertEquals(36, seats.count { it == Vote.OPEN })
        assertTrue(seats.take(27).none { it == Vote.OPEN })
    }

    @Test
    fun `nothing is condensed while everyone has a seat`() {
        val votes = votes(72, 3 to VETO)
        assertEquals(votes, condense(votes, 72))
    }
}
