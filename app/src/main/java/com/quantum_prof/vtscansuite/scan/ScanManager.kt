// scan/ScanManager.kt
package com.quantum_prof.vtscansuite.scan

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.SavedScan
import com.quantum_prof.vtscansuite.data.remote.RateLimitException
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import com.quantum_prof.vtscansuite.data.repository.SavedScansRepository
import com.quantum_prof.vtscansuite.domain.repository.ProgressCallback
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.domain.repository.VirusTotalRepository
import com.quantum_prof.vtscansuite.domain.usecase.HashFileUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Zustand eines Scans – wird app-weit geteilt und überlebt die Activity. */
sealed interface ScanState {
    data object Idle : ScanState
    data class Running(
        val phase: ScanPhase,
        val progress: Float?,
        val startedAt: Long,
        val label: String
    ) : ScanState
    /** [isNew]: gerade gescannt. Bei einem wieder geöffneten gespeicherten Bericht false. */
    data class Success(
        val report: FileReportResponse,
        val label: String,
        val isNew: Boolean,
        val refresh: Refresh = Refresh.DONE
    ) : ScanState
    data class Error(val message: String, val label: String, val limit: RateLimit? = null) : ScanState

    /** Der Nutzer hat abgebrochen. [stage] sagt ehrlich, was VirusTotal bis dahin schon hat. */
    data class Cancelled(val label: String, val stage: CancelStage) : ScanState

    /**
     * VirusTotal kennt die Datei nicht – für eine Analyse müsste sie vollständig hochgeladen
     * werden. Der Scan wartet in diesem Zustand auf die Entscheidung des Nutzers
     * ([ScanManager.confirmUpload] / [ScanManager.declineUpload]); ohne Zustimmung verlässt
     * kein Byte das Gerät.
     */
    data class UploadConsent(
        val label: String,
        val sizeBytes: Long,
        val subject: UploadSubject
    ) : ScanState
}

/** Ob ein gespeicherter Bericht gerade aufgefrischt wird. */
enum class Refresh { RUNNING, DONE, FAILED }

/** @param retryAt wann nach heutigem Wissen wieder eine Anfrage frei ist, sonst null. */
data class RateLimit(val retryAt: Long?, val isDaily: Boolean)

enum class CancelStage {
    /** Eine Datei wurde bisher nur nachgeschlagen. */
    BEFORE_UPLOAD,

    /** Ein Link wurde bisher nur nachgeschlagen. */
    BEFORE_SUBMIT,

    /** Mitten im Senden: Was angekommen ist, lässt sich von hier aus nicht sagen. */
    WHILE_SENDING,

    /** VirusTotal hat alles und rechnet ohne uns weiter. */
    AFTER_UPLOAD;

    companion object {
        fun of(phase: ScanPhase, isLink: Boolean): CancelStage = when (phase) {
            ScanPhase.CHECKING -> if (isLink) BEFORE_SUBMIT else BEFORE_UPLOAD
            ScanPhase.UPLOADING, ScanPhase.SUBMITTING -> WHILE_SENDING
            ScanPhase.ANALYZING, ScanPhase.FETCHING -> AFTER_UPLOAD
        }
    }
}

/**
 * Führt Scans in einem App-weiten Scope aus (überlebt das Schließen der Activity).
 * Zusammen mit [ScanService] (Foreground-Service) läuft der Scan auch weiter,
 * wenn die App in den Hintergrund geht oder geschlossen wird.
 */
@Singleton
class ScanManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: VirusTotalRepository,
    private val hashFileUseCase: HashFileUseCase,
    private val prefs: PrefsRepository,
    private val savedScansRepository: SavedScansRepository,
    private val budget: ApiBudgetRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow<ScanState>(ScanState.Idle)
    val state: StateFlow<ScanState> = _state.asStateFlow()

    @Volatile
    var currentLabel: String = ""
        private set

    private var job: Job? = null

    /**
     * Der laufende Vorgang. Nach einem Abbruch kann der alte noch einen letzten Fortschritt
     * melden (OkHttp sendet von eigenen Threads); nur der aktuelle darf den Zustand ändern.
     */
    private var current = Any()

    private var lastRequest: (() -> Unit)? = null

    private var isLink = false

    private fun publish(run: Any, state: ScanState) = synchronized(this) {
        if (run === current) _state.value = state
    }

    private fun newRun(): Any = Any().also { synchronized(this) { current = it } }

    /** Offene Upload-Rückfrage; wird von der UI mit true/false beantwortet. */
    @Volatile
    private var uploadDecision: CompletableDeferred<Boolean>? = null

    /**
     * Kopien ausgewählter Dateien werden nach jedem Scan gelöscht. Stirbt der Prozess mitten im
     * Scan, bleiben sie liegen und werden beim nächsten Start weggeräumt.
     */
    private val cleanup = scope.launch { runCatching { File(context.cacheDir, CACHE_DIR).deleteRecursively() } }

    fun scanUrl(url: String) {
        if (isBusy) return
        lastRequest = { scanUrl(url) }
        start(url.trim(), isLink = true) { _, key, onProgress -> repository.scanUrl(key, url, onProgress) }
    }

    fun scanApp(apkFile: File, name: String, isSystemApp: Boolean = false) {
        if (isBusy) return
        lastRequest = { scanApp(apkFile, name, isSystemApp) }
        start(name) { run, key, onProgress ->
            val subject = if (isSystemApp) UploadSubject.SYSTEM_APP else UploadSubject.INSTALLED_APP
            analyzeFile(run, key, apkFile, subject, onProgress)
        }
    }

    /** Ob gerade ein Scan läuft oder auf eine Antwort wartet. Es gibt immer nur einen. */
    val isBusy: Boolean get() = _state.value.let { it is ScanState.Running || it is ScanState.UploadConsent }

    /** @param isShared aus dem Teilen-Menü: Dann wird vor einem Upload immer gefragt. */
    fun scanUri(uri: Uri, isShared: Boolean = false) {
        if (isBusy) return
        lastRequest = { scanUri(uri, isShared) }
        val name = displayName(context, uri)
        start(name) { run, key, onProgress ->
            // Ein eigener Ordner je Scan: Ein abgebrochener räumt nie die Datei des nächsten weg.
            val dir = File(File(context.cacheDir, CACHE_DIR), UUID.randomUUID().toString())
            try {
                cleanup.join()
                val temp = copyTo(dir, uri, name)
                if (temp.length() == 0L) return@start Result.failure(Exception(context.getString(R.string.file_empty)))
                val subject = if (isShared) UploadSubject.SHARED_FILE else UploadSubject.PICKED_FILE
                analyzeFile(run, key, temp, subject, onProgress)
            } finally {
                dir.deleteRecursively()
            }
        }
    }

    /** Denselben Scan nach einem Fehler noch einmal versuchen. */
    fun retry() {
        lastRequest?.invoke()
    }

    /** Bricht den laufenden Scan ab. Bereits Gesendetes holt das nicht zurück. */
    fun cancel() {
        synchronized(this) {
            val running = _state.value as? ScanState.Running ?: return
            current = Any()
            _state.value = ScanState.Cancelled(running.label, CancelStage.of(running.phase, isLink))
        }
        job?.cancel()
    }

    /** Der Nutzer hat dem Upload dieser einen Datei zugestimmt. */
    fun confirmUpload() {
        uploadDecision?.complete(true)
    }

    /** Der Nutzer will diese Datei nicht hochladen – der Scan endet ohne Upload. */
    fun declineUpload() {
        uploadDecision?.complete(false)
    }

    /**
     * Öffnet einen gespeicherten Scan sofort und fragt danach nach einer neueren Fassung.
     * Schlägt das fehl (offline/Rate-Limit), bleibt der gespeicherte Bericht stehen.
     * Kein Foreground-Service – das ist eine schnelle In-App-Abfrage.
     */
    fun openSaved(saved: SavedScan) {
        if (isBusy) return
        job?.cancel()
        currentLabel = saved.label
        val run = newRun()
        val opened = ScanState.Success(saved.report, saved.label, isNew = false, refresh = Refresh.RUNNING)
        publish(run, opened)
        job = scope.launch {
            val key = prefs.apiKeyFlow.first()?.takeIf { it.isNotBlank() }
            val fresh = if (key.isNullOrBlank()) null
            else repository.getReport(key, saved.id, saved.isUrl).getOrNull()

            if (fresh != null && fresh.data.attributes.lastAnalysisResults.isNotEmpty()) {
                runCatching { savedScansRepository.replace(saved.copy(report = fresh)) }
                publish(run, opened.copy(report = fresh, refresh = Refresh.DONE))
            } else {
                // Ohne Schlüssel wurde gar nicht erst gefragt.
                publish(run, opened.copy(refresh = if (key.isNullOrBlank()) Refresh.DONE else Refresh.FAILED))
            }
        }
    }

    /**
     * Erst den Hash nachschlagen, dann entscheiden:
     *
     * - Bericht mit Engine-Ergebnissen vorhanden → anzeigen, die Datei bleibt auf dem Gerät.
     * - Verifizierte 404-Antwort → VirusTotal kennt die Datei nicht. Erst **nachfragen**,
     *   dann hochladen.
     * - Jeder andere Fehlschlag (Rate-Limit, ungültiger Schlüssel, Serverfehler, kein Netz)
     *   → Fehler melden. Es wird nichts hochgeladen.
     */
    private suspend fun analyzeFile(
        run: Any,
        key: String,
        file: File,
        subject: UploadSubject,
        onProgress: ProgressCallback
    ): Result<FileReportResponse> {
        onProgress(ScanPhase.CHECKING, null)
        val hash = hashFileUseCase(file)
        val lookup = repository.getFileReport(key, hash)
        val known = lookup.getOrNull()
        val error = lookup.exceptionOrNull()
        return when {
            // Bekannte Datei mit Ergebnissen: nichts verlässt das Gerät.
            known != null && known.data.attributes.lastAnalysisResults.isNotEmpty() ->
                Result.success(known)

            // Fehlschlag, der *kein* verifiziertes "unbekannt" ist: niemals hochladen.
            error != null && !UploadGate.isVerifiedUnknown(error) ->
                Result.failure(lookupFailure(error))

            // System-APKs verlassen das Gerät nie, auch nicht auf Wunsch.
            subject == UploadSubject.SYSTEM_APP ->
                Result.failure(SystemAppUploadRefusedException())

            // Unbekannt (404) oder Eintrag ohne Engine-Ergebnisse: nur ein Upload bringt
            // ein Ergebnis. Zurückfragen, sofern der Nutzer das nicht abgeschaltet hat.
            else -> {
                val mustAsk = UploadGate.mustAsk(subject, setting = prefs.askBeforeUploadFlow.first())
                if (mustAsk && !awaitUploadConsent(run, file, subject)) {
                    Result.failure(UploadDeclinedException())
                } else {
                    // Kam der Abbruch genau jetzt, geht nichts mehr raus.
                    currentCoroutineContext().ensureActive()
                    repository.uploadFile(key, file, knownHash = hash, onProgress = onProgress)
                }
            }
        }
    }

    /** Macht aus einem fehlgeschlagenen Lookup eine Meldung, die klarstellt: nichts ging raus. */
    private fun lookupFailure(error: Throwable): Throwable = when (error) {
        is RateLimitException -> error
        else -> Exception(
            (error.localizedMessage ?: "The hash lookup failed").trimEnd('.') + ". Nothing was uploaded."
        )
    }

    /**
     * Hält den Scan an und fragt die Zustimmung für genau diesen Upload ab. Kein erneuter
     * Lookup, der Scan wartet einfach an dieser Stelle.
     */
    private suspend fun awaitUploadConsent(run: Any, file: File, subject: UploadSubject): Boolean {
        val decision = CompletableDeferred<Boolean>()
        uploadDecision = decision
        publish(
            run,
            ScanState.UploadConsent(
                label = currentLabel.ifBlank { file.name },
                sizeBytes = file.length(),
                subject = subject
            )
        )
        return try {
            val granted = decision.await()
            if (granted) {
                // Sofort zurück in den Laufzustand: das Hashen einer großen APK dauert,
                // und so lange soll der Dialog nicht stehen bleiben.
                publish(run, ScanState.Running(ScanPhase.UPLOADING, 0f, System.currentTimeMillis(), currentLabel))
            }
            granted
        } finally {
            // Die Frage eines neueren Scans bleibt stehen.
            if (uploadDecision === decision) uploadDecision = null
        }
    }

    private fun start(
        label: String,
        isLink: Boolean = false,
        block: suspend (run: Any, key: String, onProgress: ProgressCallback) -> Result<FileReportResponse>
    ) {
        // Immer nur ein Scan gleichzeitig, siehe [isBusy]. Das Auffrischen eines Berichts hört auf.
        job?.cancel()
        currentLabel = label
        this.isLink = isLink
        val run = newRun()
        // Sofort, nicht erst im Hintergrund: Sonst zeigte ein neues Fenster kurz den letzten Bericht.
        publish(run, ScanState.Running(ScanPhase.CHECKING, null, System.currentTimeMillis(), label))
        job = scope.launch {
            val key = prefs.apiKeyFlow.first()?.takeIf { it.isNotBlank() }
            if (key.isNullOrBlank()) {
                publish(run, ScanState.Error("Your API key is missing or invalid.", label))
                return@launch
            }
            startService()

            val onProgress: ProgressCallback = { phase, progress ->
                val started = (_state.value as? ScanState.Running)?.startedAt ?: System.currentTimeMillis()
                publish(run, ScanState.Running(phase, progress, started, label))
            }

            val result = runCatching { block(run, key, onProgress) }.getOrElse { Result.failure(it) }
            val end = result.fold(
                onSuccess = { ScanState.Success(it, label, isNew = true) },
                onFailure = {
                    // Eine abgelehnte Upload-Rückfrage ist kein Fehler, sondern ein Abbruch.
                    if (it is UploadDeclinedException) ScanState.Idle
                    else ScanState.Error(
                        message = it.localizedMessage ?: "Scan failed.",
                        label = label,
                        limit = (it as? RateLimitException)?.let { error -> limitFor(error) }
                    )
                }
            )
            publish(run, end)
        }
    }

    private suspend fun limitFor(error: RateLimitException): RateLimit {
        val now = System.currentTimeMillis()
        val isDaily = budget.usedToday.first() >= budget.dailyLimit.first()
        val retryAt = error.retryAfterMs?.let { now + it } ?: budget.nextRequestAt(now)
        return RateLimit(retryAt.takeUnless { isDaily }, isDaily)
    }

    /** Ergebnis als gesehen markieren (nur wenn gerade kein Scan läuft). */
    fun acknowledge() {
        // Wird die Upload-Rückfrage weggetippt, gilt das als Ablehnung – sonst würde der
        // wartende Scan für immer hängen.
        if (_state.value is ScanState.UploadConsent) {
            declineUpload()
            return
        }
        synchronized(this) {
            if (_state.value is ScanState.Running) return
            current = Any()
            _state.value = ScanState.Idle
        }
        // Wird ein gespeicherter Bericht geschlossen, darf seine Auffrischung ihn nicht zurückholen.
        job?.cancel()
    }

    private fun startService() {
        runCatching {
            ContextCompat.startForegroundService(context, Intent(context, ScanService::class.java))
        }
    }

    // -------- Datei-Hilfsfunktionen --------
    /**
     * Kopiert die gewählte Datei in [dir]. Der Dateiname stammt aus einem fremden
     * ContentProvider und wird deshalb bereinigt – sonst könnte ein Name wie
     * "../databases/x" außerhalb des Cache-Verzeichnisses landen.
     */
    private suspend fun copyTo(dir: File, uri: Uri, name: String): File {
        val copying = currentCoroutineContext()
        try {
            dir.mkdirs()
            val copy = File(dir, sanitizeFileName(name))
            context.contentResolver.openInputStream(uri)!!.use { input ->
                copy.outputStream().use { output ->
                    val buffer = ByteArray(COPY_BUFFER)
                    while (true) {
                        // Große Dateien brauchen Zeit; ein Abbruch soll nicht bis zum Ende weiterkopieren.
                        copying.ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                    }
                }
            }
            return copy
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Freigabe abgelaufen, Datei weg, Anbieter abgestürzt: Für den Nutzer ist es dasselbe.
            throw IOException(context.getString(R.string.file_unreadable), e)
        }
    }

    /** Entfernt Pfadanteile und Sonderzeichen aus einem vom Nutzer/Provider gelieferten Namen. */
    private fun sanitizeFileName(name: String): String {
        val base = name.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trimStart('.')
            .take(120)
        return base.ifBlank { "upload" }
    }

    internal companion object {
        /** Unterverzeichnis im Cache für die temporären Kopien ausgewählter Dateien. */
        private const val CACHE_DIR = "scan_uploads"

        private const val COPY_BUFFER = 64 * 1024

        /** Wie die Datei heißt. Antwortet die fremde App nicht, bleibt das Ende der Adresse. */
        fun displayName(context: Context, uri: Uri): String {
            val name = if (uri.scheme != "content") null else runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null }
            }.getOrNull()
            return readableFileName(name ?: uri.lastPathSegment)
        }

        /**
         * Der Name zum Anzeigen. Er kommt aus einer fremden App: Zeilenumbrüche und Zeichen, die
         * die Schreibrichtung umkehren, könnten eine „.apk“ wie ein „.pdf“ aussehen lassen.
         */
        fun readableFileName(raw: String?): String = raw.orEmpty()
            .filterNot { it.isISOControl() || it.category == CharCategory.FORMAT }
            .substringAfterLast('/')
            .trim()
            .let { if (it.length > 120) it.take(80) + "\u2026" + it.takeLast(39) else it }
            .ifEmpty { "file" }
    }
}
