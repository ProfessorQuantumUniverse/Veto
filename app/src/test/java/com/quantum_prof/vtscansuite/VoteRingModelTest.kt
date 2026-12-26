package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.AnalysisStats
import com.quantum_prof.vtscansuite.data.model.EngineResult
import com.quantum_prof.vtscansuite.ui.components.votering.OPEN_SEATS
import com.quantum_prof.vtscansuite.ui.components.votering.RingArc
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.Vote.ABSTAINED
import com.quantum_prof.vtscansuite.ui.components.votering.Vote.CLEAR
import com.quantum_prof.vtscansuite.ui.components.votering.Vote.DOUBT
import com.quantum_prof.vtscansuite.ui.components.votering.Vote.VETO
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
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
        assertEquals(CLEAR, Vote.of("undetected"))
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
        assertEquals(listOf(DOUBT, CLEAR, CLEAR, VETO), ballots.map { it.vote })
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
    fun `a single veto is widened around its seat`() {
        // 72 Plätze zu je 5 Grad: Platz 18 hat seine Mitte bei 92,5 Grad.
        assertArc(87.5f, 10f, VETO, miniArcs(votes(72, 18 to VETO), 10f).single())
    }

    @Test
    fun `neighbours merge without growing beyond their seats`() {
        assertArc(90f, 15f, VETO, miniArcs(votes(72, 18 to VETO, 19 to VETO, 20 to VETO), 10f).single())
    }

    @Test
    fun `vetoes that touch after widening merge`() {
        assertArc(87.5f, 20f, VETO, miniArcs(votes(72, 18 to VETO, 20 to VETO), 10f).single())
        assertEquals(2, miniArcs(votes(72, 18 to VETO, 21 to VETO), 10f).size)
    }

    @Test
    fun `merging works across twelve o'clock`() {
        assertArc(355f, 10f, VETO, miniArcs(votes(72, 71 to VETO, 0 to VETO), 10f).single())
        assertArc(347.5f, 20f, VETO, miniArcs(votes(72, 70 to VETO, 0 to VETO), 10f).single())
    }

    @Test
    fun `a veto wins over an overlapping doubt`() {
        val arcs = miniArcs(votes(72, 18 to VETO, 19 to DOUBT), 10f)
        assertEquals(2, arcs.size)
        assertArc(87.5f, 10f, VETO, arcs[0])
        assertArc(97.5f, 5f, DOUBT, arcs[1])
    }

    @Test
    fun `a doubt next to a veto across twelve o'clock is cut, not doubled`() {
        val arcs = miniArcs(votes(72, 71 to VETO, 0 to DOUBT), 10f)
        assertEquals(1, arcs.count { it.vote == DOUBT })
        assertArc(2.5f, 5f, DOUBT, arcs.single { it.vote == DOUBT })
    }

    @Test
    fun `unanimous vetoes close the ring`() {
        assertEquals(listOf(RingArc(0f, 360f, VETO)), miniArcs(List(5) { VETO }, 10f))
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
}
