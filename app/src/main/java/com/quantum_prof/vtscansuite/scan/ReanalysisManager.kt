// scan/ReanalysisManager.kt
package com.quantum_prof.vtscansuite.scan

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.quantum_prof.vtscansuite.MainActivity
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.model.AnalysisResponse
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.FileUploadResponse
import com.quantum_prof.vtscansuite.data.model.savedScanFrom
import com.quantum_prof.vtscansuite.data.remote.BudgetExhaustedException
import com.quantum_prof.vtscansuite.data.remote.RateLimitException
import com.quantum_prof.vtscansuite.data.remote.VtHttpException
import com.quantum_prof.vtscansuite.data.repository.BudgetReserver
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import com.quantum_prof.vtscansuite.data.repository.SavedScansRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import retrofit2.Response

/** Die drei Schritte einer erneuten Analyse, getrennt von Retrofit, damit sie testbar sind. */
interface ReanalysisBackend {
    /** `POST /files/{id}/analyse` bzw. `POST /urls/{id}/analyse`. */
    suspend fun request(apiKey: String, id: String, isUrl: Boolean): Response<FileUploadResponse>

    /** `GET /analyses/{id}`. */
    suspend fun analysisStatus(apiKey: String, analysisId: String): Response<AnalysisResponse>

    /** Der aktuelle Bericht; das Repository reserviert dafür selbst Kontingent. */
    suspend fun freshReport(apiKey: String, id: String, isUrl: Boolean): Result<FileReportResponse>
}

/** Warum eine erneute Analyse nicht ging. Die Oberfläche macht daraus übersetzte Hinweise. */
enum class ReanalysisFailure { NO_KEY, BUSY, BUDGET, RATE_LIMITED, AUTH, NOT_FOUND, UNSUPPORTED, SERVER, NETWORK, UNKNOWN }

/**
 * Zustand der erneuten Analyse eines Elements ([itemId] = `data.id` des Berichts).
 * Wichtig für die Oberfläche: "angenommen" heißt nicht "fertig".
 */
sealed interface ReanalysisState {
    val itemId: String

    /** Die Anfrage geht gerade raus. */
    data class Requesting(override val itemId: String) : ReanalysisState

    /** VirusTotal hat die Anfrage angenommen und analysiert; das Ergebnis steht noch aus. */
    data class Accepted(override val itemId: String, val analysisId: String) : ReanalysisState

    /** Die neue Analyse ist fertig und der neue Bericht geladen. */
    data class Completed(override val itemId: String, val report: FileReportResponse) : ReanalysisState

    /** Angenommen, aber nach [waitedMinutes] Minuten noch nicht fertig. Kein Fehler. */
    data class StillRunning(override val itemId: String, val waitedMinutes: Int) : ReanalysisState

    /**
     * Gescheitert. [accepted] sagt, ob VirusTotal die Anfrage schon angenommen hatte (dann läuft
     * die Analyse dort trotzdem und nur das Abholen ging nicht). [code] ist der HTTP-Status,
     * [detail] ein unveränderter technischer Text (ohne Schlüssel), falls es einen gibt.
     */
    data class Failed(
        override val itemId: String,
        val failure: ReanalysisFailure,
        val accepted: Boolean = false,
        val code: Int? = null,
        val detail: String? = null,
        val retryAfterSeconds: Long? = null
    ) : ReanalysisState
}

/**
 * Ablauf einer erneuten Analyse, ohne Android: Kontingent prüfen, Sperre nehmen, anfragen,
 * den Status in wachsenden Abständen abfragen, dann den neuen Bericht laden.
 *
 * Jede eigene Anfrage reserviert vorher eine Einheit vom gemeinsamen Tageskontingent
 * ([BudgetReserver]), wie das Repository es für alle anderen Anfragen tut. Die
 * [BulkWorkGate]-Sperre verhindert, dass parallel ein Scan, eine Hash-Prüfung oder ein
 * Upload-Stapel läuft; das hält auch das Minutenlimit der kostenlosen Schlüssel ein.
 */
class ReanalysisRunner(
    private val backend: ReanalysisBackend,
    private val budget: BudgetReserver,
    private val gate: BulkWorkGate,
    private val sleeper: suspend (Long) -> Unit = { delay(it) },
    private val awaitSpacing: suspend () -> Unit = { gate.awaitSpacing() }
) {
    suspend fun run(apiKey: String?, itemId: String, isUrl: Boolean, emit: (ReanalysisState) -> Unit) {
        if (apiKey.isNullOrBlank()) return emit(ReanalysisState.Failed(itemId, ReanalysisFailure.NO_KEY))
        // Vorab prüfen, ob wenigstens Anfrage, eine Statusabfrage und der Bericht hineinpassen.
        val probe = budget.tryReserve(MIN_REQUESTS)
            ?: return emit(ReanalysisState.Failed(itemId, ReanalysisFailure.BUDGET))
        probe.release()
        if (!gate.tryAcquire(GATE_OWNER)) {
            return emit(ReanalysisState.Failed(itemId, ReanalysisFailure.BUSY, detail = gate.describeBusy()))
        }
        try {
            emit(ReanalysisState.Requesting(itemId))
            awaitSpacing()
            val analysisId = when (val r = call { backend.request(apiKey, itemId, isUrl) }) {
                is Call.Ok -> (r.response.body() as? FileUploadResponse)?.data?.id
                    ?: return emit(ReanalysisState.Failed(itemId, ReanalysisFailure.UNKNOWN, code = r.response.code()))
                is Call.Failed -> return emit(r.toState(itemId, accepted = false))
            }
            emit(ReanalysisState.Accepted(itemId, analysisId))
            if (!awaitCompletion(apiKey, itemId, analysisId, emit)) return
            backend.freshReport(apiKey, itemId, isUrl).fold(
                onSuccess = { emit(ReanalysisState.Completed(itemId, it)) },
                onFailure = { if (it is CancellationException) throw it; emit(classify(it).toState(itemId, accepted = true)) }
            )
        } finally {
            gate.release(GATE_OWNER)
        }
    }

    /** True, wenn die Analyse fertig ist. Sonst ist ein Endzustand schon gemeldet. */
    private suspend fun awaitCompletion(
        apiKey: String,
        itemId: String,
        analysisId: String,
        emit: (ReanalysisState) -> Unit
    ): Boolean {
        var waitedMs = 0L
        var nextDelay = POLL_INITIAL_MS
        var polls = 0
        var networkErrors = 0
        while (polls < MAX_POLLS && waitedMs < TIMEOUT_MS) {
            sleeper(nextDelay)
            waitedMs += nextDelay
            nextDelay = (nextDelay * 3 / 2).coerceAtMost(POLL_MAX_MS)
            polls++
            when (val r = call { backend.analysisStatus(apiKey, analysisId) }) {
                is Call.Ok -> {
                    networkErrors = 0
                    if ((r.response.body() as? AnalysisResponse)?.data?.attributes?.status == "completed") return true
                }
                is Call.Failed -> when (r.failure) {
                    // VirusTotal bremst: nicht abbrechen, nur länger warten.
                    ReanalysisFailure.RATE_LIMITED -> {
                        val wait = (r.retryAfterSeconds ?: 60L).coerceIn(1, 120) * 1000
                        sleeper(wait); waitedMs += wait
                    }
                    ReanalysisFailure.NETWORK -> if (++networkErrors > MAX_NETWORK_RETRIES) {
                        emit(r.toState(itemId, accepted = true)); return false
                    }
                    else -> { emit(r.toState(itemId, accepted = true)); return false }
                }
            }
        }
        emit(ReanalysisState.StillRunning(itemId, waitedMinutes = ((waitedMs + 30_000) / 60_000).toInt()))
        return false
    }

    private sealed interface Call {
        data class Ok(val response: Response<*>) : Call
        data class Failed(
            val failure: ReanalysisFailure,
            val code: Int? = null,
            val detail: String? = null,
            val retryAfterSeconds: Long? = null
        ) : Call {
            fun toState(itemId: String, accepted: Boolean) =
                ReanalysisState.Failed(itemId, failure, accepted, code, detail, retryAfterSeconds)
        }
    }

    /** Eine eigene Anfrage, mit Reservierung vorher und Freigabe in jedem Fall. */
    private suspend fun call(block: suspend () -> Response<*>): Call {
        val reservation = budget.tryReserve(1) ?: return Call.Failed(ReanalysisFailure.BUDGET)
        return try {
            val response = block()
            if (response.isSuccessful) Call.Ok(response) else httpFailure(response)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            classify(e)
        } finally {
            reservation.release()
        }
    }

    private fun httpFailure(response: Response<*>): Call.Failed {
        val code = response.code()
        return when {
            code == 429 -> Call.Failed(
                ReanalysisFailure.RATE_LIMITED, code,
                retryAfterSeconds = response.headers()["Retry-After"]?.trim()?.toLongOrNull()
            )
            code == 401 || code == 403 -> Call.Failed(ReanalysisFailure.AUTH, code)
            code == 404 -> Call.Failed(ReanalysisFailure.NOT_FOUND, code)
            code in 400..499 -> Call.Failed(ReanalysisFailure.UNSUPPORTED, code)
            else -> Call.Failed(ReanalysisFailure.SERVER, code)
        }
    }

    private fun classify(e: Throwable): Call.Failed = when (e) {
        is BudgetExhaustedException -> Call.Failed(ReanalysisFailure.BUDGET)
        is RateLimitException -> Call.Failed(ReanalysisFailure.RATE_LIMITED, 429, retryAfterSeconds = e.retryAfterSeconds)
        is VtHttpException -> when (e.code) {
            401, 403 -> Call.Failed(ReanalysisFailure.AUTH, e.code)
            404 -> Call.Failed(ReanalysisFailure.NOT_FOUND, e.code)
            in 400..499 -> Call.Failed(ReanalysisFailure.UNSUPPORTED, e.code)
            else -> Call.Failed(ReanalysisFailure.SERVER, e.code)
        }
        // Texte von OkHttp/Java enthalten keinen Schlüssel (VtApiKeyGuard nennt ihn nie).
        is IOException -> Call.Failed(ReanalysisFailure.NETWORK, detail = e.message)
        else -> Call.Failed(ReanalysisFailure.UNKNOWN, detail = e.message)
    }

    companion object {
        /** Name in der [BulkWorkGate]-Sperre; andere sehen dafür "Another VirusTotal operation is running". */
        const val GATE_OWNER = "reanalysis"

        /** Anfrage, eine Statusabfrage, Bericht: darunter lohnt der Versuch nicht. */
        const val MIN_REQUESTS = 3
        private const val POLL_INITIAL_MS = 20_000L
        private const val POLL_MAX_MS = 60_000L
        private const val TIMEOUT_MS = 5 * 60_000L
        private const val MAX_POLLS = 8
        private const val MAX_NETWORK_RETRIES = 2

        /** Höchstens so viele Anfragen kostet ein Durchlauf ohne Ratenbremse (für den Hinweis). */
        const val MAX_REQUESTS = 1 + MAX_POLLS + 1
    }
}

/**
 * Hält eine erneute Analyse am Leben, auch wenn der Bericht geschlossen wird. Ist sie fertig,
 * wird ein gespeicherter Scan aktualisiert und eine Benachrichtigung gezeigt (die eine
 * gekoppelte Wear-OS-Uhr spiegelt).
 */
@Singleton
class ReanalysisManager @Inject constructor(
    @ApplicationContext private val context: Context,
    backend: ReanalysisBackend,
    budget: BudgetReserver,
    gate: BulkWorkGate,
    private val prefs: PrefsRepository,
    private val savedScans: SavedScansRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val runner = ReanalysisRunner(backend, budget, gate)

    private val _state = MutableStateFlow<ReanalysisState?>(null)
    /** Die letzte bzw. laufende erneute Analyse; null, solange keine angefragt wurde. */
    val state: StateFlow<ReanalysisState?> = _state.asStateFlow()

    /** True, solange eine erneute Analyse läuft. Ein zweiter Start wird dann ignoriert. */
    val isRunning: Boolean
        get() = _state.value.let { it is ReanalysisState.Requesting || it is ReanalysisState.Accepted }

    fun start(itemId: String, isUrl: Boolean, label: String) {
        if (isRunning) return
        _state.value = ReanalysisState.Requesting(itemId)
        scope.launch {
            val key = prefs.apiKeyFlow.first()
            runner.run(key, itemId, isUrl) { s ->
                _state.value = s
                if (s is ReanalysisState.Completed) scope.launch { onCompleted(s, label) }
            }
        }
    }

    /** Hinweis ausblenden. Eine laufende Analyse wird nicht abgebrochen. */
    fun dismiss(itemId: String) {
        if (!isRunning && _state.value?.itemId == itemId) _state.value = null
    }

    private suspend fun onCompleted(done: ReanalysisState.Completed, label: String) {
        val saved = savedScans.savedScans.first().firstOrNull { it.id == done.itemId }
        if (saved != null) savedScans.upsert(savedScanFrom(done.report, labelOverride = saved.label))
        notifyDone(done.report, saved?.label ?: label)
    }

    private fun notifyDone(report: FileReportResponse, label: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val stats = report.data.attributes.lastAnalysisStats
        val verdict = when {
            stats.malicious > 0 -> context.getString(R.string.notif_flag_malicious, stats.malicious, stats.total)
            stats.suspicious > 0 -> context.getString(R.string.notif_flag_suspicious, stats.suspicious, stats.total)
            else -> context.getString(R.string.notif_no_engine_threat)
        }
        val open = PendingIntent.getActivity(
            context, REQUEST_CODE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        ScanNotifications.ensureChannels(context)
        val notification = NotificationCompat.Builder(context, ScanNotifications.CHANNEL_RESULT)
            .setSmallIcon(R.drawable.ic_scan_notification)
            .setContentTitle(context.getString(R.string.reanalysis_notif_title))
            .setContentText(context.getString(R.string.reanalysis_notif_text, label.ifBlank { report.data.id.take(12) }, verdict))
            .setStyle(NotificationCompat.BigTextStyle())
            // Wie die übrigen Ergebnisse: auf dem gesperrten Bildschirm ohne Namen und Ergebnis.
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private companion object {
        const val NOTIFICATION_ID = 1007
        const val REQUEST_CODE = 1007
    }
}
