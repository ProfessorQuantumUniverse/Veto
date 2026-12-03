package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.remote.BudgetExhaustedException
import com.quantum_prof.vtscansuite.data.remote.RateLimitException
import com.quantum_prof.vtscansuite.data.remote.UploadNotStartedException
import com.quantum_prof.vtscansuite.data.remote.VtHttpException
import com.quantum_prof.vtscansuite.scan.BulkWorkGate
import com.quantum_prof.vtscansuite.scan.ErrorText
import com.quantum_prof.vtscansuite.scan.SystemAppUploadRefusedException
import com.quantum_prof.vtscansuite.scan.UploadDeclinedException
import com.quantum_prof.vtscansuite.scan.UploadQueueRunner
import java.io.IOException
import javax.net.ssl.SSLHandshakeException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The VirusTotal integration (protected files) reports errors as English text. [ErrorText]
 * recognises each of them; these tests produce the messages from the real classes wherever
 * their constructors allow, so a changed wording upstream fails here instead of silently
 * showing English in Turkish or German.
 */
class ErrorTextTest {

    private val en = ResourceText.source("values")
    private val others = listOf("values-tr", "values-de").associateWith { ResourceText.source(it) }

    private fun detail(error: Throwable): String = when (val v = UploadQueueRunner.classify(error)) {
        is UploadQueueRunner.Verdict.Failed -> v.detail
        is UploadQueueRunner.Verdict.Uncertain -> v.detail
        else -> error("no detail for $v")
    }

    private fun gateMessage(owner: String?): String {
        val gate = BulkWorkGate()
        if (owner != null) assertTrue(gate.tryAcquire(owner))
        return gate.describeBusy()
    }

    /** Every fixed message the protected code can show, produced from the code where possible. */
    private val fixedMessages: List<String> by lazy {
        listOf(
            RateLimitException().message!!,
            BudgetExhaustedException(afterSubmission = false).message!!,
            BudgetExhaustedException(afterSubmission = true).message!!,
            UploadDeclinedException().message!!,
            SystemAppUploadRefusedException().message!!,
            gateMessage(BulkWorkGate.HASH_CHECK),
            gateMessage(BulkWorkGate.UPLOAD),
            gateMessage(BulkWorkGate.SINGLE_SCAN),
            gateMessage("someone-else"),
            detail(UploadNotStartedException(IOException("x"))),
            detail(SSLHandshakeException("x")),
            detail(IOException("Blocked: the API key is only ever sent to virustotal.com over HTTPS.")),
            detail(IOException("x")),
            detail(IllegalStateException("x")),
            // Not reachable through a public constructor or private helper; copied from the source.
            "Blocked: the API key is only ever sent to virustotal.com over HTTPS.", // VtApiKeyGuard
            "VirusTotal returned an upload address outside virustotal.com. Nothing was uploaded.", // repository
            "VirusTotal is still analyzing this item. Please try again in a minute.", // repository
            "Your API key is missing or invalid.", // ScanManager
            "Scan failed.", // ScanManager
            "Unable to read the selected file.", // ScanManager
            "The hash lookup failed.", // ScanManager
            "No connection. Nothing was uploaded.", // UploadQueue retry exhausted
            "The upload did not start." // UploadQueue, UploadNotStartedException without cause
        )
    }

    private val codedMessages: List<Pair<String, Int>> by lazy {
        listOf(
            detail(VtHttpException(413, "x")) to 413,
            detail(VtHttpException(503, "x")) to 503,
            // VirusTotalRepositoryImpl.httpError(code, context): "$context (code $code)"
            "API error (code 404)" to 404,
            "Upload error (code 500)" to 500,
            "Could not obtain an upload URL (code 502)" to 502,
            "Could not submit the URL (code 400)" to 400
        )
    }

    @Test
    fun `english output is exactly the original text`() {
        for (raw in fixedMessages + codedMessages.map { it.first }) {
            assertEquals(raw, ErrorText.localize(en, raw))
        }
    }

    @Test
    fun `every protected message is translated in turkish and german`() {
        for ((folder, text) in others) {
            for (raw in fixedMessages) {
                val out = ErrorText.localize(text, raw)
                assertNotEquals("$folder still English: $raw", raw, out)
                assertFalse("$folder fell back to the generic text for: $raw", out.contains("\n"))
            }
        }
    }

    @Test
    fun `http codes survive translation`() {
        for ((folder, text) in others) {
            for ((raw, code) in codedMessages) {
                val out = ErrorText.localize(text, raw)
                assertNotEquals("$folder: $raw", raw, out)
                assertTrue("$folder lost the code in: $out", out.contains(code.toString()))
                assertFalse(out.contains("\n"))
            }
        }
    }

    @Test
    fun `the nothing-uploaded suffix is translated around the inner message`() {
        val raw = RateLimitException().message + " Nothing was uploaded."
        assertEquals(raw, ErrorText.localize(en, raw))
        val de = ErrorText.localize(others.getValue("values-de"), raw)
        assertTrue(de, de.startsWith("Anfragelimit erreicht") && de.endsWith("Es wurde nichts hochgeladen."))
    }

    @Test
    fun `raw network details are kept under a translated explanation`() {
        val raw = "Unable to resolve host \"www.virustotal.com\": No address associated with hostname"
        val enOut = ErrorText.localize(en, raw)
        assertTrue(enOut, enOut.startsWith("No internet connection") && enOut.endsWith("Details: $raw"))
        val trOut = ErrorText.localize(others.getValue("values-tr"), raw)
        assertTrue(trOut, trOut.startsWith("İnternet bağlantısı yok") && trOut.endsWith(raw))
        val timeout = ErrorText.localize(others.getValue("values-de"), "timeout")
        assertTrue(timeout, timeout.startsWith("Die Verbindung zu VirusTotal hat zu lange gedauert"))
    }

    @Test
    fun `lookup failure of a raw message keeps suffix before the detail`() {
        val raw = "Failed to connect to www.virustotal.com/1.2.3.4:443 Nothing was uploaded."
        val out = ErrorText.localize(en, raw)
        assertEquals(
            "Could not connect to VirusTotal. Nothing was uploaded.\nDetails: Failed to connect to www.virustotal.com/1.2.3.4:443",
            out
        )
    }

    @Test
    fun `unknown text is shown as a detail, never dropped`() {
        val out = ErrorText.localize(others.getValue("values-de"), "Something odd 42")
        assertEquals("Etwas ist schiefgelaufen.\nDetails: Something odd 42", out)
        assertEquals(en.get(R.string.err_scan_failed), ErrorText.localize(en, null))
    }
}
