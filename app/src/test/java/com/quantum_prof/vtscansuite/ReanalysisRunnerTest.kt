package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.AnalysisAttributes
import com.quantum_prof.vtscansuite.data.model.AnalysisData
import com.quantum_prof.vtscansuite.data.model.AnalysisResponse
import com.quantum_prof.vtscansuite.data.model.AnalysisStats
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.FileUploadResponse
import com.quantum_prof.vtscansuite.data.model.ReportAttributes
import com.quantum_prof.vtscansuite.data.model.ReportData
import com.quantum_prof.vtscansuite.data.model.UploadData
import com.quantum_prof.vtscansuite.data.remote.BudgetExhaustedException
import com.quantum_prof.vtscansuite.data.repository.BudgetReserver
import com.quantum_prof.vtscansuite.data.repository.RequestBudget
import com.quantum_prof.vtscansuite.scan.BulkWorkGate
import com.quantum_prof.vtscansuite.scan.ErrorText
import com.quantum_prof.vtscansuite.scan.ReanalysisBackend
import com.quantum_prof.vtscansuite.scan.ReanalysisFailure
import com.quantum_prof.vtscansuite.scan.ReanalysisRunner
import com.quantum_prof.vtscansuite.scan.ReanalysisState
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

/**
 * Mocked tests of the reanalysis flow: no network, no API key, no quota used. They check the
 * state sequence, the error mapping, the budget and the shared lock, not VirusTotal itself.
 */
class ReanalysisRunnerTest {

    private class FakeBackend : ReanalysisBackend {
        var requestResponse: () -> Response<FileUploadResponse> = { Response.success(FileUploadResponse(UploadData("analysis", "an-1"))) }
        var statuses: MutableList<() -> Response<AnalysisResponse>> = mutableListOf()
        var report: () -> Result<FileReportResponse> = { Result.success(report("item")) }
        val requests = mutableListOf<Pair<String, Boolean>>()
        val statusCalls = AtomicInteger()
        var gateWhileRequesting: CompletableDeferred<Unit>? = null

        override suspend fun request(apiKey: String, id: String, isUrl: Boolean): Response<FileUploadResponse> {
            requests += id to isUrl
            gateWhileRequesting?.await()
            return requestResponse()
        }

        override suspend fun analysisStatus(apiKey: String, analysisId: String): Response<AnalysisResponse> {
            val i = statusCalls.getAndIncrement()
            return (statuses.getOrNull(i) ?: statuses.lastOrNull() ?: { status("queued") })()
        }

        override suspend fun freshReport(apiKey: String, id: String, isUrl: Boolean) = report()
    }

    private class CountingBudget(limit: Int) : BudgetReserver {
        val inner = RequestBudget(limit) { spent.get() }
        val spent = AtomicInteger()
        override suspend fun tryReserve(requests: Int): RequestBudget.Reservation? {
            val r = inner.tryReserve(requests) ?: return null
            // A request that is reserved counts as spent once the probe is excluded.
            if (requests == 1) spent.incrementAndGet()
            return r
        }
    }

    private val slept = mutableListOf<Long>()

    private fun runner(backend: FakeBackend, budget: BudgetReserver = CountingBudget(500), gate: BulkWorkGate = BulkWorkGate()) =
        ReanalysisRunner(backend, budget, gate, sleeper = { slept += it }, awaitSpacing = {})

    private fun run(r: ReanalysisRunner, key: String? = "KEY", id: String = "item", isUrl: Boolean = false): List<ReanalysisState> {
        val states = mutableListOf<ReanalysisState>()
        runBlocking { r.run(key, id, isUrl) { states += it } }
        return states
    }

    @Test
    fun `a file is requested, polled until completed and the new report is delivered`() {
        val backend = FakeBackend().apply { statuses = mutableListOf({ status("queued") }, { status("in-progress") }, { status("completed") }) }
        val gate = BulkWorkGate()
        val budget = CountingBudget(500)
        val states = run(runner(backend, budget, gate))
        assertTrue(states[0] is ReanalysisState.Requesting)
        assertEquals(ReanalysisState.Accepted("item", "an-1"), states[1])
        assertTrue(states.last() is ReanalysisState.Completed)
        assertEquals(listOf("item" to false), backend.requests)
        assertEquals(3, backend.statusCalls.get())
        // Accepted must come before any result: "requested" is never shown as "done".
        assertEquals(1, states.count { it is ReanalysisState.Completed })
        assertTrue(gate.tryAcquire("next")) // lock released
        runBlocking { assertEquals(500 - 4, budget.inner.available()) } // 1 request + 3 polls, report is the repository's
    }

    @Test
    fun `urls use the url endpoint`() {
        val backend = FakeBackend().apply { statuses = mutableListOf({ status("completed") }) }
        run(runner(backend), id = "u-1", isUrl = true)
        assertEquals(listOf("u-1" to true), backend.requests)
    }

    @Test
    fun `without a key nothing is sent`() {
        val backend = FakeBackend()
        val states = run(runner(backend), key = null)
        assertEquals(listOf(ReanalysisState.Failed("item", ReanalysisFailure.NO_KEY)), states)
        assertTrue(backend.requests.isEmpty())
    }

    @Test
    fun `too little budget left means nothing is sent`() {
        val backend = FakeBackend()
        val states = run(runner(backend, budget = CountingBudget(ReanalysisRunner.MIN_REQUESTS - 1)))
        assertEquals(ReanalysisFailure.BUDGET, (states.single() as ReanalysisState.Failed).failure)
        assertTrue(backend.requests.isEmpty())
    }

    @Test
    fun `a running scan blocks the request and the reason is translated`() {
        val gate = BulkWorkGate().apply { assertTrue(tryAcquire(BulkWorkGate.SINGLE_SCAN)) }
        val backend = FakeBackend()
        val failed = run(runner(backend, gate = gate)).single() as ReanalysisState.Failed
        assertEquals(ReanalysisFailure.BUSY, failed.failure)
        assertTrue(backend.requests.isEmpty())
        val tr = ErrorText.localize(ResourceText.source("values-tr"), failed.detail)
        assertNotEquals(failed.detail, tr)
    }

    @Test
    fun `a second request while one is running is refused by the shared lock`() = runBlocking {
        val gate = BulkWorkGate()
        val hold = CompletableDeferred<Unit>()
        val backend = FakeBackend().apply { gateWhileRequesting = hold; statuses = mutableListOf({ status("completed") }) }
        val r = runner(backend, gate = gate)
        val first = async { val s = mutableListOf<ReanalysisState>(); r.run("KEY", "item", false) { s += it }; s }
        while (backend.requests.isEmpty()) kotlinx.coroutines.delay(5)
        val second = mutableListOf<ReanalysisState>()
        r.run("KEY", "item", false) { second += it }
        hold.complete(Unit)
        assertTrue(first.await().last() is ReanalysisState.Completed)
        assertEquals(ReanalysisFailure.BUSY, (second.single() as ReanalysisState.Failed).failure)
        assertEquals(1, backend.requests.size)
    }

    @Test
    fun `http errors on the request map to clear reasons and nothing counts as accepted`() {
        val cases = mapOf(
            401 to ReanalysisFailure.AUTH, 403 to ReanalysisFailure.AUTH, 404 to ReanalysisFailure.NOT_FOUND,
            400 to ReanalysisFailure.UNSUPPORTED, 409 to ReanalysisFailure.UNSUPPORTED, 500 to ReanalysisFailure.SERVER
        )
        for ((code, expected) in cases) {
            val backend = FakeBackend().apply { requestResponse = { err(code) } }
            val failed = run(runner(backend)).last() as ReanalysisState.Failed
            assertEquals("code $code", expected, failed.failure)
            assertEquals(code, failed.code)
            assertFalse(failed.accepted)
            assertEquals(0, backend.statusCalls.get())
        }
    }

    @Test
    fun `rate limit on the request reports the wait time`() {
        val backend = FakeBackend().apply { requestResponse = { err(429, retryAfter = "30") } }
        val failed = run(runner(backend)).last() as ReanalysisState.Failed
        assertEquals(ReanalysisFailure.RATE_LIMITED, failed.failure)
        assertEquals(30L, failed.retryAfterSeconds)
    }

    @Test
    fun `a network error keeps the raw detail but never the key`() {
        val backend = FakeBackend().apply { requestResponse = { throw IOException("Unable to resolve host \"www.virustotal.com\"") } }
        val states = run(runner(backend))
        val failed = states.last() as ReanalysisState.Failed
        assertEquals(ReanalysisFailure.NETWORK, failed.failure)
        assertTrue(failed.detail!!.startsWith("Unable to resolve host"))
        assertFalse(states.joinToString().contains("KEY"))
    }

    @Test
    fun `an analysis that does not finish ends as still running, within the request limit`() {
        val backend = FakeBackend().apply { statuses = mutableListOf({ status("queued") }) }
        val budget = CountingBudget(500)
        val last = run(runner(backend, budget)).last()
        assertTrue(last is ReanalysisState.StillRunning)
        assertTrue((last as ReanalysisState.StillRunning).waitedMinutes in 4..6)
        assertTrue(backend.statusCalls.get() + 1 <= ReanalysisRunner.MAX_REQUESTS - 1)
        runBlocking { assertEquals(500, budget.inner.available() + budget.spent.get()) }
    }

    @Test
    fun `rate limiting while polling waits and continues`() {
        val backend = FakeBackend().apply {
            statuses = mutableListOf({ err(429, retryAfter = "45") }, { status("completed") })
        }
        val states = run(runner(backend))
        assertTrue(states.last() is ReanalysisState.Completed)
        assertTrue(slept.contains(45_000L))
    }

    @Test
    fun `budget running out after acceptance says the request was accepted`() {
        val backend = FakeBackend()
        // probe (3) passes, request (1) and one poll (1) pass, then nothing is left
        val failed = run(runner(backend, budget = CountingBudget(ReanalysisRunner.MIN_REQUESTS))).last() as ReanalysisState.Failed
        assertEquals(ReanalysisFailure.BUDGET, failed.failure)
        assertTrue(failed.accepted)
    }

    @Test
    fun `report failure after completion is reported as accepted`() {
        val backend = FakeBackend().apply {
            statuses = mutableListOf({ status("completed") })
            report = { Result.failure(BudgetExhaustedException()) }
        }
        val failed = run(runner(backend)).last() as ReanalysisState.Failed
        assertEquals(ReanalysisFailure.BUDGET, failed.failure)
        assertTrue(failed.accepted)
    }

    @Test
    fun `texts say requested is not finished, in all three languages`() {
        val en = ResourceText.strings("values")
        assertTrue(en.getValue("reanalysis_waiting_body").contains("not the new result yet"))
        for (folder in ResourceText.LOCALE_FOLDERS) {
            val s = ResourceText.strings(folder)
            assertNotEquals(folder, s.getValue("reanalysis_waiting_title"), s.getValue("reanalysis_done_title"))
        }
        val de = ResourceText.source("values-de")
        assertEquals(
            "VirusTotal bittet Veto um eine Pause. Warte etwa 1 Sekunde und versuche es dann erneut.",
            de.plural(R.plurals.reanalysis_err_rate_wait, 1, 1L)
        )
    }

    companion object {
        fun status(s: String) = Response.success(AnalysisResponse(AnalysisData("an-1", "analysis", AnalysisAttributes(status = s))))

        fun report(id: String) = FileReportResponse(
            ReportData(id = id, type = "file", attributes = ReportAttributes(lastAnalysisStats = AnalysisStats(harmless = 60, undetected = 10)))
        )

        fun <T> err(code: Int, retryAfter: String? = null): Response<T> {
            val raw = okhttp3.Response.Builder()
                .code(code)
                .message("error")
                .protocol(Protocol.HTTP_1_1)
                .request(Request.Builder().url("https://www.virustotal.com/api/v3/").build())
                .apply { if (retryAfter != null) header("Retry-After", retryAfter) }
                .build()
            return Response.error(ByteArray(0).toResponseBody(null), raw)
        }
    }
}
