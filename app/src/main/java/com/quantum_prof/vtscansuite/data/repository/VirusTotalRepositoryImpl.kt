// app/src/main/java/com/quantum_prof/vtscansuite/data/repository/VirusTotalRepositoryImpl.kt
package com.quantum_prof.vtscansuite.data.repository

import android.util.Base64
import com.quantum_prof.vtscansuite.data.model.CommentData
import com.quantum_prof.vtscansuite.data.model.DomainAttributes
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.Quota
import com.quantum_prof.vtscansuite.data.remote.NoConnectionException
import com.quantum_prof.vtscansuite.data.remote.PollSchedule
import com.quantum_prof.vtscansuite.data.remote.ProgressRequestBody
import com.quantum_prof.vtscansuite.data.remote.RateLimitException
import com.quantum_prof.vtscansuite.data.remote.VTScanApiService
import com.quantum_prof.vtscansuite.data.remote.VtApiKeyGuard
import com.quantum_prof.vtscansuite.data.remote.VtHttpException
import com.quantum_prof.vtscansuite.domain.repository.DailyQuota
import com.quantum_prof.vtscansuite.domain.repository.ProgressCallback
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.domain.repository.VirusTotalRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.internal.http2.StreamResetException
import retrofit2.Response
import java.io.EOFException
import java.io.File
import java.net.ProtocolException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import javax.inject.Inject
import javax.net.ssl.SSLException
import kotlin.time.Duration.Companion.milliseconds

class VirusTotalRepositoryImpl @Inject constructor(
    private val api: VTScanApiService
) : VirusTotalRepository {

    private val sizeLimit32MB = 32 * 1024 * 1024 // 32 Megabytes
    private val analysisTimeoutMs = 6 * 60_000L     // bis zu 6 Minuten auf den Abschluss warten

    // Statusabfragen beginnen im Free-Tier-Takt und werden dann seltener (siehe PollSchedule).
    private val analysisPollInitialMs = 15_000L
    private val analysisPollMaxMs = 75_000L

    // Danach den Report nachladen, bis die Engine-Ergebnisse tatsächlich da sind.
    private val populateRetries = 5
    private val populateInitialMs = 5_000L
    private val populateMaxMs = 30_000L

    override suspend fun getFileReport(apiKey: String, hash: String): Result<FileReportResponse> {
        return try {
            val response = api.getFileReport(apiKey, hash)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(httpError(response, "API error"))
            }
        } catch (e: Exception) {
            failed(e)
        }
    }

    override suspend fun getReport(apiKey: String, id: String, isUrl: Boolean): Result<FileReportResponse> {
        return try {
            val response = if (isUrl) api.getUrlReport(apiKey, id) else api.getFileReport(apiKey, id)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(httpError(response, "API error"))
            }
        } catch (e: Exception) {
            failed(e)
        }
    }

    override suspend fun uploadFile(
        apiKey: String,
        file: File,
        knownHash: String?,
        onProgress: ProgressCallback
    ): Result<FileReportResponse> {
        return try {
            // Der Aufrufer hat die Datei für den Lookup schon gehasht – eine große APK ein
            // zweites Mal komplett zu lesen, wäre reine Verschwendung.
            val fileHash = knownHash ?: calculateSha256(file)

            onProgress(ScanPhase.UPLOADING, 0f)
            val rawBody = file.asRequestBody("application/octet-stream".toMediaTypeOrNull())
            val progressBody = ProgressRequestBody(rawBody) { fraction ->
                onProgress(ScanPhase.UPLOADING, fraction)
            }
            val body = MultipartBody.Part.createFormData("file", file.name, progressBody)

            // 1. Datei hochladen
            val uploadResponse = if (file.length() <= sizeLimit32MB) {
                api.uploadFile(apiKey, body)
            } else {
                val urlResponse = api.getUploadUrl(apiKey)
                if (!urlResponse.isSuccessful || urlResponse.body() == null) {
                    return Result.failure(httpError(urlResponse, "Could not obtain an upload URL"))
                }
                val uploadUrl = urlResponse.body()!!.data
                // Die Ziel-URL kommt aus einer API-Antwort. Vor dem ersten Byte prüfen, dass
                // sie wirklich zu VirusTotal gehört – sonst ginge der API-Schlüssel mit.
                if (!VtApiKeyGuard.isVirusTotalHttps(uploadUrl)) {
                    return Result.failure(
                        Exception("VirusTotal returned an upload address outside virustotal.com. Nothing was uploaded.")
                    )
                }
                api.uploadFileToUrl(uploadUrl, apiKey, body)
            }

            if (uploadResponse.isSuccessful && uploadResponse.body() != null) {
                val analysisId = uploadResponse.body()!!.data.id

                // 2. Warten, bis die Analyse abgeschlossen ist
                awaitAnalysisCompletion(apiKey, analysisId, onProgress)

                // 3. Datei-Report nachladen, bis die Engine-Ergebnisse tatsächlich vorhanden sind
                onProgress(ScanPhase.FETCHING, null)
                fetchPopulatedReport(apiKey, fileHash, isUrl = false, onProgress)
            } else {
                Result.failure(httpError(uploadResponse, "Upload error"))
            }
        } catch (e: Exception) {
            failed(e)
        }
    }

    override suspend fun scanUrl(
        apiKey: String,
        url: String,
        onProgress: ProgressCallback
    ): Result<FileReportResponse> {
        return try {
            val normalized = normalizeUrl(url)
            val precomputedId = vtUrlId(normalized)

            // 1. Schnellpfad: bereits bekannte (und analysierte) URL direkt abrufen
            onProgress(ScanPhase.CHECKING, null)
            val cached = api.getUrlReport(apiKey, precomputedId)
            if (cached.isSuccessful && cached.body().isPopulated()) return Result.success(cached.body()!!)
            // Kein Kontingent mehr: Einreichen brächte nur dieselbe Antwort.
            if (cached.code() == 429) return Result.failure(httpError(cached, "API error"))

            // 2. URL zur Analyse einreichen
            onProgress(ScanPhase.SUBMITTING, null)
            val submit = api.submitUrl(apiKey, normalized)
            if (!submit.isSuccessful || submit.body() == null) {
                return Result.failure(httpError(submit, "Could not submit the URL"))
            }
            val analysisId = submit.body()!!.data.id

            // 3. Auf Abschluss warten und zuverlässige url_id einsammeln
            val urlInfoId = awaitAnalysisCompletion(apiKey, analysisId, onProgress)

            // 4. Endgültigen URL-Bericht nachladen, bis die Engine-Ergebnisse vorhanden sind
            onProgress(ScanPhase.FETCHING, null)
            val finalId = urlInfoId ?: precomputedId
            fetchPopulatedReport(apiKey, finalId, isUrl = true, onProgress)
        } catch (e: Exception) {
            failed(e)
        }
    }

    /**
     * Pollt /analyses/{id} bis der Status "completed" ist (oder das Zeitlimit erreicht ist).
     * Der Abstand zwischen den Abfragen wächst ([PollSchedule]), und bei einem Rate-Limit
     * wird zusätzlich so lange gewartet, wie VirusTotal es per "Retry-After" vorgibt.
     * Liefert (falls vorhanden) die url_info.id aus der Analyse-Antwort zurück.
     */
    private suspend fun awaitAnalysisCompletion(
        apiKey: String,
        analysisId: String,
        onProgress: ProgressCallback
    ): String? {
        val deadline = System.currentTimeMillis() + analysisTimeoutMs
        val schedule = PollSchedule(analysisPollInitialMs, analysisPollMaxMs)
        var urlInfoId: String? = null
        while (System.currentTimeMillis() < deadline) {
            onProgress(ScanPhase.ANALYZING, null)
            delay(schedule.nextDelayMs().milliseconds)
            val response = runCatching { api.getAnalysisReport(apiKey, analysisId) }.getOrNull()
                ?: continue
            if (response.code() == 429) {
                // Rate-Limit: nicht sofort erneut fragen.
                response.retryAfterMs()?.let { delay(it.milliseconds) }
                continue
            }
            val body = response.body()
            if (response.isSuccessful && body != null) {
                urlInfoId = body.meta?.urlInfo?.id ?: urlInfoId
                if (body.data.attributes.status == "completed") {
                    return urlInfoId
                }
            }
        }
        return urlInfoId
    }

    /** Wartezeit aus dem "Retry-After"-Header (nur das Sekunden-Format, das VirusTotal sendet). */
    private fun Response<*>.retryAfterMs(): Long? =
        headers()["Retry-After"]?.trim()?.toLongOrNull()
            ?.coerceIn(0, 120)
            ?.times(1_000)

    /**
     * Lädt den Report (Datei oder URL) wiederholt nach, bis Engine-Ergebnisse vorhanden sind.
     * Nötig, weil das Objekt direkt nach Abschluss der Analyse noch leer sein kann
     * (sonst landet man fälschlich im "Kein Urteil"-Zustand). Sind nach allen Versuchen
     * keine Ergebnisse da, wird ein eindeutiger Fehler statt eines leeren Berichts geliefert.
     */
    private suspend fun fetchPopulatedReport(
        apiKey: String,
        id: String,
        isUrl: Boolean,
        onProgress: ProgressCallback
    ): Result<FileReportResponse> {
        var last = getReport(apiKey, id, isUrl)
        val schedule = PollSchedule(populateInitialMs, populateMaxMs, factor = 1.8)
        var tries = 0
        while (tries < populateRetries) {
            if (last.getOrNull().isPopulated()) return last
            onProgress(ScanPhase.ANALYZING, null) // VirusTotal stellt das Ergebnis noch fertig
            delay(schedule.nextDelayMs().milliseconds)
            tries++
            last = getReport(apiKey, id, isUrl)
        }
        return if (last.getOrNull().isPopulated()) {
            last
        } else if (last.isSuccess) {
            Result.failure(Exception("VirusTotal is still analyzing this item. Please try again in a minute."))
        } else {
            last
        }
    }

    /** Ein Bericht gilt als befüllt, sobald Engine-Ergebnisse vorliegen. */
    private fun FileReportResponse?.isPopulated(): Boolean {
        val attrs = this?.data?.attributes ?: return false
        return attrs.lastAnalysisResults.isNotEmpty() || attrs.lastAnalysisStats.total > 0
    }

    override suspend fun getComments(apiKey: String, id: String, isUrl: Boolean, limit: Int): Result<List<CommentData>> =
        try {
            val response = api.getComments(apiKey, if (isUrl) "urls" else "files", id, limit)
            val body = response.body()
            if (response.isSuccessful && body != null) Result.success(body.data)
            else Result.failure(httpError(response, "Comments failed"))
        } catch (e: Exception) {
            failed(e)
        }

    override suspend fun getDomainReport(apiKey: String, domain: String): Result<DomainAttributes> =
        try {
            val response = api.getDomainReport(apiKey, domain)
            val body = response.body()
            if (response.isSuccessful && body != null) Result.success(body.data.attributes)
            else Result.failure(httpError(response, "Domain lookup failed"))
        } catch (e: Exception) {
            failed(e)
        }

    override suspend fun getDailyQuota(apiKey: String): Result<DailyQuota?> =
        try {
            val response = api.getUserQuotas(apiKey, apiKey)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(dailyQuotaOf(body.data.attributes.quotas))
            } else {
                Result.failure(httpError(response, "Quota lookup failed"))
            }
        } catch (e: Exception) {
            failed(e)
        }

    /** Ein Abbruch ist kein Fehlschlag und geht weiter. Alles andere bekommt einen verständlichen Satz. */
    private fun failed(e: Exception): Result<Nothing> = Result.failure(
        when (e) {
            is CancellationException -> throw e
            // Auch die SerializationException: gültiges JSON, aber nicht die erwartete Form.
            is IllegalArgumentException -> Exception("VirusTotal sent an answer Veto couldn't read.", e)
            is UnknownHostException, is SocketException, is SocketTimeoutException, is ProtocolException,
            is EOFException, is SSLException, is StreamResetException -> NoConnectionException(e)
            else -> e
        }
    )

    /**
     * Bildet HTTP-Fehlercodes auf Exceptions ab – 429 wird zum spezifischen Rate-Limit-Hinweis.
     * Alles andere behält seinen Status-Code, damit die Aufrufer ein echtes "nicht gefunden"
     * (404) von einem Fehlschlag unterscheiden können.
     */
    private fun httpError(response: Response<*>, context: String): Exception {
        val code = response.code()
        return if (code == 429) RateLimitException(response.retryAfterMs())
        else VtHttpException(code, "$context (code $code)")
    }

    private fun calculateSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        file.inputStream().use { input ->
            var bytesRead = input.read(buffer)
            while (bytesRead != -1) {
                digest.update(buffer, 0, bytesRead)
                bytesRead = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /** Ergänzt ein Schema, falls keines vorhanden ist (VirusTotal erwartet eine vollständige URL). */
    private fun normalizeUrl(url: String): String {
        val trimmed = url.trim()
        return if (HAS_SCHEME.containsMatchIn(trimmed)) trimmed
        else "http://$trimmed"
    }

    /** VirusTotal URL-Identifier: base64(url) url-safe, ohne Padding. */
    private fun vtUrlId(url: String): String =
        Base64.encodeToString(
            url.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )

    private companion object {
        val HAS_SCHEME = Regex("^https?://", RegexOption.IGNORE_CASE)
    }
}

/**
 * Liest das Tageskontingent aus der Kontingent-Liste des User-Objekts. Reine Funktion,
 * damit sie ohne Netzwerk testbar ist. Fehlt der Eintrag oder ist er unplausibel, gibt es
 * null, und Veto bleibt bei seiner eigenen Zählung.
 */
internal fun dailyQuotaOf(quotas: Map<String, Quota>): DailyQuota? {
    val daily = quotas["api_requests_daily"] ?: return null
    if (daily.allowed <= 0) return null
    return DailyQuota(
        used = daily.used.coerceIn(0, Int.MAX_VALUE.toLong()).toInt(),
        allowed = daily.allowed.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    )
}
