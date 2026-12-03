// scan/ErrorText.kt
package com.quantum_prof.vtscansuite.scan

import androidx.annotation.StringRes
import com.quantum_prof.vtscansuite.R

/**
 * Übersetzt die Fehlermeldungen, die als englischer Text aus der VirusTotal-Anbindung kommen
 * (Repository, ScanManager, UploadQueue, BulkWorkGate, VtApiKeyGuard). Diese Dateien bleiben
 * unverändert; hier wird jede ihrer festen Meldungen erkannt und durch die Ressource ersetzt.
 *
 * Für Englisch ergeben die Ressourcen genau den Ursprungstext (siehe Test). Unbekannte Texte,
 * etwa von OkHttp oder dem Betriebssystem, werden nicht übersetzt: sie erscheinen als
 * "Details" unter einer übersetzten Erklärung.
 */
object ErrorText {

    /** Feste Meldungen der geschützten Dateien, wörtlich. */
    private val exact: Map<String, Int> = mapOf(
        // data/remote/VtApiException.kt
        "Rate limit reached. The free VirusTotal API allows 4 requests per minute and 500 per day. " +
            "Please wait about a minute and try again." to R.string.err_rate_limit,
        "The file was submitted, but Veto's daily request budget is used up, so the result can't be fetched now. " +
            "Check again after midnight UTC." to R.string.err_budget_after_submit,
        "Veto's daily request budget is used up, so nothing was sent. It resets at midnight UTC." to R.string.err_budget,
        // data/remote/VtApiKeyGuard.kt
        "Blocked: the API key is only ever sent to virustotal.com over HTTPS." to R.string.err_key_guard,
        // data/repository/VirusTotalRepositoryImpl.kt
        "VirusTotal returned an upload address outside virustotal.com. Nothing was uploaded." to R.string.err_upload_address,
        "VirusTotal is still analyzing this item. Please try again in a minute." to R.string.err_still_analyzing,
        // scan/BulkWorkGate.kt
        "An app hash check is running. Stop it or wait until it finishes, then try again." to R.string.err_busy_hash,
        "An upload batch is running. Stop it or wait until it finishes, then try again." to R.string.err_busy_upload,
        "Another scan is running. Wait until it finishes, then try again." to R.string.err_busy_scan,
        "Another VirusTotal operation is running. Try again in a moment." to R.string.err_busy_other,
        // scan/ScanManager.kt
        "Your API key is missing or invalid." to R.string.err_api_key,
        "Scan failed." to R.string.err_scan_failed,
        "Unable to read the selected file." to R.string.err_read_file,
        "The hash lookup failed." to R.string.err_lookup_failed,
        // scan/UploadGate.kt
        "Upload cancelled. The file stayed on your device." to R.string.err_upload_declined,
        "VirusTotal has no report for this system app, and system APKs are never uploaded. " +
            "They belong to the device manufacturer and may contain device-specific parts." to R.string.err_system_app,
        // scan/UploadQueue.kt
        "No connection. Nothing was uploaded." to R.string.err_no_connection_nothing,
        "The upload did not start." to R.string.err_upload_not_started,
        "The upload did not start. Nothing was uploaded." to R.string.err_upload_not_started_nothing,
        "The secure connection could not be set up." to R.string.err_tls_setup,
        "The request was blocked to protect your API key." to R.string.err_blocked_key,
        "The connection broke during the upload. The file may or may not have arrived." to R.string.err_connection_broke,
        "The upload ended unexpectedly. The file may or may not have arrived." to R.string.err_upload_ended,
    )

    /** Meldungen mit HTTP-Status: der Code bleibt als Zahl erhalten. */
    private val withCode: List<Pair<Regex, Int>> = listOf(
        // scan/UploadQueue.kt
        Regex("""VirusTotal rejected the file \(code (\d+)\)\.""") to R.string.err_vt_rejected_file,
        Regex("""VirusTotal answered with an error \(code (\d+)\)\. The file may or may not have arrived\.""") to
            R.string.err_vt_error_uncertain,
        // data/repository/VirusTotalRepositoryImpl.kt, httpError(code, context)
        Regex("""API error \(code (\d+)\)""") to R.string.err_http_api,
        Regex("""Upload error \(code (\d+)\)""") to R.string.err_http_upload,
        Regex("""Could not obtain an upload URL \(code (\d+)\)""") to R.string.err_http_upload_url,
        Regex("""Could not submit the URL \(code (\d+)\)""") to R.string.err_http_submit_url,
    )

    /** ScanManager.lookupFailure hängt diesen Satz an jede andere Meldung an. */
    private const val NOTHING_UPLOADED = " Nothing was uploaded."

    /** Typische Rohtexte von Netzwerkfehlern (OkHttp, Java), nach Art eingeordnet. */
    private val network: List<Pair<Regex, Int>> = listOf(
        Regex("""^Unable to resolve host""", RegexOption.IGNORE_CASE) to R.string.err_net_no_host,
        Regex("""timed? ?out|timeout""", RegexOption.IGNORE_CASE) to R.string.err_net_timeout,
        Regex("""^Failed to connect|Connection refused|Network is unreachable|connection reset|Software caused connection abort""", RegexOption.IGNORE_CASE) to
            R.string.err_net_connect,
        Regex("""SSL|TLS|certificate|Trust anchor|Chain validation""", RegexOption.IGNORE_CASE) to R.string.err_net_tls,
    )

    /** Eine übersetzte Meldung und, falls nötig, der unveränderte technische Rohtext. */
    data class Localized(val message: String, val detail: String? = null)

    fun localize(text: TextSource, raw: String?): String {
        val result = resolve(text, raw)
        return if (result.detail == null) result.message
        else text.get(R.string.err_with_detail, result.message, result.detail)
    }

    fun resolve(text: TextSource, raw: String?): Localized {
        val message = raw?.trim().orEmpty()
        if (message.isEmpty()) return Localized(text.get(R.string.err_scan_failed))
        exact[message]?.let { return Localized(text.get(it)) }
        for ((pattern, id) in withCode) {
            val m = pattern.matchEntire(message) ?: continue
            return Localized(text.get(id, m.groupValues[1].toInt()))
        }
        if (message.endsWith(NOTHING_UPLOADED) && message.length > NOTHING_UPLOADED.length) {
            val inner = resolve(text, message.removeSuffix(NOTHING_UPLOADED))
            return inner.copy(message = text.get(R.string.err_with_nothing_uploaded, inner.message))
        }
        for ((pattern, id) in network) {
            if (pattern.containsMatchIn(message)) return Localized(text.get(id), detail = message)
        }
        return Localized(text.get(R.string.err_unexpected), detail = message)
    }

    /** Alle Ressourcen, die hier verwendet werden (für den Vollständigkeitstest). */
    @StringRes
    internal fun allIds(): List<Int> = exact.values + withCode.map { it.second } + network.map { it.second } +
        listOf(R.string.err_with_detail, R.string.err_with_nothing_uploaded, R.string.err_unexpected)
}
