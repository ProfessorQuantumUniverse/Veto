package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.AnalysisAttributes
import com.quantum_prof.vtscansuite.data.model.AnalysisData
import com.quantum_prof.vtscansuite.data.model.AnalysisResponse
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.FileUploadResponse
import com.quantum_prof.vtscansuite.data.model.UploadData
import com.quantum_prof.vtscansuite.data.repository.BudgetReserver
import com.quantum_prof.vtscansuite.data.repository.RequestBudget
import com.quantum_prof.vtscansuite.scan.BulkWorkGate
import com.quantum_prof.vtscansuite.scan.ReanalysisBackend
import com.quantum_prof.vtscansuite.scan.ReanalysisRunner
import com.quantum_prof.vtscansuite.scan.ReanalysisState
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

/**
 * Bounded stress tests of the reanalysis flow with a mocked backend (no network, no key, no quota).
 * They check invariants that must hold whatever VirusTotal answers: every run ends in exactly
 * one terminal state, the lock is always released, no budget reservation leaks, and no run
 * sends more requests than [ReanalysisRunner.MAX_REQUESTS].
 */
class ReanalysisStressTest {

    /** A backend that answers randomly (seeded, so failures are reproducible). */
    private class ChaosBackend(seed: Int) : ReanalysisBackend {
        private val random = Random(seed)
        val calls = AtomicInteger()

        private fun <T> chaos(ok: () -> Response<T>): Response<T> {
            calls.incrementAndGet()
            return when (random.nextInt(10)) {
                0 -> throw IOException("Connection reset")
                1 -> throw SocketTimeoutException("timeout")
                2 -> ReanalysisRunnerTest.err(429, retryAfter = "${random.nextInt(0, 200)}")
                3 -> ReanalysisRunnerTest.err(listOf(400, 401, 403, 404, 500, 502, 503).random(random))
                4 -> throw SerializationException("Unexpected JSON token") // malformed body
                5 -> Response.success(null) // empty body
                else -> ok()
            }
        }

        override suspend fun request(apiKey: String, id: String, isUrl: Boolean) =
            chaos { Response.success(FileUploadResponse(UploadData("analysis", "an-$id"))) }

        override suspend fun analysisStatus(apiKey: String, analysisId: String) = chaos {
            val status = listOf("queued", "in-progress", "completed").random(random)
            Response.success(AnalysisResponse(AnalysisData(analysisId, "analysis", AnalysisAttributes(status = status))))
        }

        override suspend fun freshReport(apiKey: String, id: String, isUrl: Boolean): Result<FileReportResponse> {
            calls.incrementAndGet()
            return if (random.nextInt(4) == 0) Result.failure(IOException("offline")) else Result.success(ReanalysisRunnerTest.report(id))
        }
    }

    private class Budget(limit: Int) : BudgetReserver {
        val inner = RequestBudget(limit) { 0 }
        override suspend fun tryReserve(requests: Int) = inner.tryReserve(requests)
    }

    private fun isTerminal(s: ReanalysisState) =
        s is ReanalysisState.Completed || s is ReanalysisState.Failed || s is ReanalysisState.StillRunning

    @Test
    fun `500 sequential runs against random failures keep every invariant`() = runBlocking {
        val gate = BulkWorkGate()
        val budget = Budget(500)
        val outcomes = mutableMapOf<String, Int>()
        repeat(500) { i ->
            val backend = ChaosBackend(seed = i)
            val runner = ReanalysisRunner(backend, budget, gate, sleeper = {}, awaitSpacing = {})
            val states = mutableListOf<ReanalysisState>()
            runner.run("KEY", "item-$i", isUrl = i % 2 == 0) { states += it }
            assertEquals("run $i: exactly one terminal state", 1, states.count(::isTerminal))
            assertTrue("run $i: terminal state is last", isTerminal(states.last()))
            assertTrue("run $i: at most ${ReanalysisRunner.MAX_REQUESTS} requests, was ${backend.calls.get()}",
                backend.calls.get() <= ReanalysisRunner.MAX_REQUESTS)
            assertTrue("run $i: lock released", gate.tryAcquire("probe")); gate.release("probe")
            assertEquals("run $i: no reservation left", 500, budget.inner.available())
            val key = states.last().let { if (it is ReanalysisState.Failed) "Failed.${it.failure}" else it::class.simpleName!! }
            outcomes[key] = (outcomes[key] ?: 0) + 1
        }
        // The seeds must exercise success as well as failure, or the test proves nothing.
        assertTrue(outcomes.toString(), (outcomes["Completed"] ?: 0) > 0)
        assertTrue(outcomes.toString(), outcomes.keys.count { it.startsWith("Failed.") } >= 4)
        println("reanalysis stress outcomes: $outcomes")
    }

    @Test
    fun `50 concurrent starts never overlap and leak nothing`() = runBlocking {
        repeat(20) { round ->
            val gate = BulkWorkGate()
            val budget = Budget(500)
            val runner = ReanalysisRunner(ChaosBackend(seed = 1000 + round), budget, gate, sleeper = {}, awaitSpacing = {})
            val results = (1..50).map {
                async(Dispatchers.Default) {
                    val s = mutableListOf<ReanalysisState>()
                    runner.run("KEY", "item", false) { s += it }
                    s
                }
            }.awaitAll()
            results.forEach { assertEquals(1, it.count(::isTerminal)) }
            val started = results.count { s -> s.any { it is ReanalysisState.Requesting } }
            assertTrue("round $round: at least one run", started >= 1)
            assertTrue(gate.tryAcquire("probe"))
            assertEquals(500, budget.inner.available())
        }
    }
}
