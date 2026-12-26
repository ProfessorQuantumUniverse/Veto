// ui/dashboard/DashboardViewModel.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.data.model.DomainAttributes
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.SavedScan
import com.quantum_prof.vtscansuite.data.model.savedScanFrom
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.data.repository.AppScanCacheRepository
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import com.quantum_prof.vtscansuite.data.repository.SavedScansRepository
import com.quantum_prof.vtscansuite.domain.repository.VirusTotalRepository
import com.quantum_prof.vtscansuite.ui.results.DomainInfo
import com.quantum_prof.vtscansuite.ui.results.CommentsInfo
import com.quantum_prof.vtscansuite.data.remote.VtHttpException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import androidx.compose.ui.graphics.ImageBitmap
import com.quantum_prof.vtscansuite.domain.usecase.AppIconLoader
import com.quantum_prof.vtscansuite.domain.usecase.ExtractApkUseCase
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.scan.AppCheckManager
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.scan.ScanManager
import com.quantum_prof.vtscansuite.scan.ScanState
import com.quantum_prof.vtscansuite.scan.UploadSubject
import com.quantum_prof.vtscansuite.security.BuildIntegrity
import com.quantum_prof.vtscansuite.ui.wording.Wording
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val scanManager: ScanManager,
    private val appCheckManager: AppCheckManager,
    private val appScanCache: AppScanCacheRepository,
    private val apiBudget: ApiBudgetRepository,
    private val extractApkUseCase: ExtractApkUseCase,
    private val appIconLoader: AppIconLoader,
    private val prefsRepository: PrefsRepository,
    private val savedScansRepository: SavedScansRepository,
    private val buildIntegrity: BuildIntegrity,
    private val vtRepository: VirusTotalRepository
) : ViewModel() {

    // UI-Status leitet sich vom app-weiten ScanManager ab (überlebt die Activity)
    val uiState: StateFlow<DashboardState> = scanManager.state
        .map { it.toDashboardState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardState.Idle)

    /** Hochzählen lädt die Liste neu (Ziehen zum Aktualisieren). */
    private val refreshTrigger = MutableStateFlow(0)

    /** Seit dem letzten Einlesen deinstalliert. */
    private val removed = MutableStateFlow<Set<String>>(emptySet())

    /**
     * Die Liste folgt den Einstellungen (System-Apps, WebAPKs) und meldet dabei einen
     * eigenen Ladezustand – sonst stünde beim Umschalten sekundenlang die alte Liste da.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val appList: StateFlow<AppListState> = combine(
        prefsRepository.showSystemAppsFlow,
        prefsRepository.hideWebApksFlow,
        refreshTrigger
    ) { includeSystem, hideWebApks, _ -> includeSystem to hideWebApks }
        .flatMapLatest { (includeSystem, hideWebApks) ->
            flow {
                emit(AppListState.Loading)
                val apps = withContext(Dispatchers.IO) {
                    runCatching { extractApkUseCase.getInstalledApps(includeSystem, hideWebApks) }
                        .getOrDefault(emptyList())
                }
                removed.value = emptySet()
                emit(AppListState.Ready(apps))
            }
        }
        .combine(removed) { list, gone ->
            if (list is AppListState.Ready && gone.isNotEmpty()) {
                AppListState.Ready(list.apps.filterNot { it.packageName in gone })
            } else list
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppListState.Loading)

    /** Lädt ein App-Icon, sobald eine Zeile sichtbar wird. */
    val loadAppIcon: suspend (String) -> ImageBitmap? = appIconLoader::load

    /** Wie viele WebAPK-Verknüpfungen installiert sind (Text in den Einstellungen). */
    val webApkCount: StateFlow<Int> = flow { emit(extractApkUseCase.countWebApks()) }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val hideWebApks: StateFlow<Boolean> = prefsRepository.hideWebApksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    /** Gemerkte Hash-Ergebnisse, nach Paketnamen. */
    val appRecords: StateFlow<Map<String, AppScanRecord>> = appScanCache.records
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    /** Stand des Sammellaufs. */
    val bulkCheck: StateFlow<BulkCheckState> = appCheckManager.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BulkCheckState.Idle)

    /** Heute verbrauchte VirusTotal-Anfragen (lokal mitgezählt). */
    val requestsUsedToday: StateFlow<Int> = apiBudget.usedToday
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /** Tageslimit: 500, bis der Abgleich mit VirusTotal das echte Limit des Schlüssels kennt. */
    val dailyLimit: StateFlow<Int> = apiBudget.dailyLimit
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ApiBudgetRepository.DAILY_LIMIT)

    val showSystemApps: StateFlow<Boolean> = prefsRepository.showSystemAppsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _clipboardUrl = MutableStateFlow<String?>(null)
    val clipboardUrl: StateFlow<String?> = _clipboardUrl.asStateFlow()

    /** Ob ein Schlüssel da ist. Null, bis er gelesen ist: So blitzt kein „API key required“ auf. */
    val hasKey: StateFlow<Boolean?> = prefsRepository.apiKeyFlow
        .map { !it.isNullOrBlank() }
        // Das Entschlüsseln im Keystore kann dauern.
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Gelöschtes verschwindet sofort. Bis es auch auf dem Speicher fehlt, dauert es bei vielen Berichten. */
    private val deleted = MutableStateFlow<Set<String>>(emptySet())

    val savedScans: StateFlow<List<SavedScan>> = savedScansRepository.savedScans
        .combine(deleted) { scans, gone -> if (gone.isEmpty()) scans else scans.filterNot { it.id in gone } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val showHelp: StateFlow<Boolean> = prefsRepository.showHelpFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    /**
     * Nicht null, wenn diese Installation nicht mit dem Schlüssel des Entwicklers signiert
     * ist. Wegtippen gilt nur bis zum nächsten Start: Eine veränderte Kopie soll ihre Nutzer
     * nicht dauerhaft stummschalten können.
     */
    private val _unofficialBuild = MutableStateFlow<BuildIntegrity.Result?>(null)
    val unofficialBuild: StateFlow<BuildIntegrity.Result?> = _unofficialBuild.asStateFlow()

    fun dismissUnofficialBuildNotice() {
        _unofficialBuild.value = null
    }

    /** Rückfrage vor jedem Upload – an, solange der Nutzer sie nicht abgeschaltet hat. */
    val askBeforeUpload: StateFlow<Boolean> = prefsRepository.askBeforeUploadFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    init {
        viewModelScope.launch(Dispatchers.Default) {
            val result = buildIntegrity.check()
            if (!result.official) _unofficialBuild.value = result
        }

        // Kontingent mit VirusTotal abgleichen: beim Start und nach jedem Schlüsselwechsel.
        viewModelScope.launch {
            var previousKey: String? = null
            prefsRepository.apiKeyFlow
                .map { it?.takeIf(String::isNotBlank) }
                .distinctUntilChanged()
                .collect { key ->
                    if (previousKey != null && key != previousKey) apiBudget.resetServerQuota()
                    previousKey = key
                    if (key != null) syncQuota(key)
                }
        }

        // ... und nach jedem Sammellauf, damit die Planung des nächsten Laufs stimmt.
        viewModelScope.launch {
            appCheckManager.state
                .map { it is BulkCheckState.Finished }
                .distinctUntilChanged()
                .collect { finished -> if (finished) syncQuota() }
        }

        // Ergebnisse zu deinstallierten Apps verwerfen. Bewusst über *alle* Pakete, nicht
        // über die gefilterte Liste: sonst flöge beim Ausblenden von System-Apps deren
        // Ergebnis gleich mit.
        noticeUninstalled()
        viewModelScope.launch { extractApkUseCase.removals().collect { noticeUninstalled() } }

        // Das Ergebnis einer einzeln gestarteten App-Prüfung landet im selben Cache wie
        // der Sammellauf – sonst stünde in der Liste weiter "unbekannt".
        viewModelScope.launch {
            scanManager.state.collect { state ->
                val app = pendingSingleCheck ?: return@collect
                when (state) {
                    is ScanState.Success -> {
                        appCheckManager.recordSingleResult(app, state.report)
                        pendingSingleCheck = null
                    }

                    // Dieser Zustand wird nur nach einer bestätigten 404 erreicht: die App
                    // ist VirusTotal unbekannt. Das gehört in die Liste, egal wie der
                    // Nutzer die Upload-Frage beantwortet.
                    is ScanState.UploadConsent -> appCheckManager.recordUnknown(app)

                    is ScanState.Error, is ScanState.Cancelled -> pendingSingleCheck = null
                    else -> Unit
                }
            }
        }
    }

    /**
     * Gleicht Liste, Ring und Ergebnisse mit dem ab, was wirklich noch installiert ist. Wurde ein
     * Deinstallieren abgebrochen, ist die App noch da, und nichts ändert sich.
     */
    fun noticeUninstalled() {
        viewModelScope.launch(Dispatchers.IO) {
            val installed = extractApkUseCase.installedPackageNames()
            if (installed.isEmpty()) return@launch // Nicht lesbar heißt nicht: alles weg.
            appCheckManager.forgetUninstalled(installed)
            removed.value = appList.value.appsOrEmpty.map { it.packageName }.filterNot { it in installed }.toSet() +
                removed.value.filterNot { it in installed }
        }
    }

    /**
     * Holt den Tagesstand von VirusTotal. Still: Schlägt der Abgleich fehl (offline,
     * Limit erreicht), bleibt Veto bei seiner eigenen Zählung.
     */
    private suspend fun syncQuota(knownKey: String? = null) {
        val key = knownKey ?: prefsRepository.apiKeyFlow.first()?.takeIf(String::isNotBlank) ?: return
        val quota = withContext(Dispatchers.IO) { vtRepository.getDailyQuota(key) }.getOrNull() ?: return
        apiBudget.applyServerQuota(quota.used, quota.allowed)
    }

    // ---- Domain-Prüfung im Link-Bericht ----

    private val _domainInfo = MutableStateFlow<DomainInfo?>(null)
    val domainInfo: StateFlow<DomainInfo?> = _domainInfo.asStateFlow()

    /** Pro Sitzung nur einmal je Domain fragen: jeder Aufruf kostet Kontingent. */
    private val domainCache = mutableMapOf<String, DomainInfo>()

    /** Für Link-Berichte den Domain-Bericht laden; für Datei-Berichte nichts tun. */
    fun loadDomainFor(report: FileReportResponse) {
        val attr = report.data.attributes
        val domain = DomainInfo.hostOf(attr.url) ?: run { _domainInfo.value = null; return }
        domainCache[domain]?.let { _domainInfo.value = it; return }
        _domainInfo.value = DomainInfo.Loading(domain)
        viewModelScope.launch {
            val key = prefsRepository.apiKeyFlow.first()?.takeIf(String::isNotBlank)
            val result = if (key == null) null
            else withContext(Dispatchers.IO) { vtRepository.getDomainReport(key, domain) }
            val info: DomainInfo = result?.fold<DomainInfo, DomainAttributes>(
                onSuccess = { DomainInfo.Ready(domain, it) },
                onFailure = { DomainInfo.Unavailable(domain, notFound = (it as? VtHttpException)?.code == 404) }
            ) ?: DomainInfo.Unavailable(domain, notFound = false)
            // Nur Erfolge merken; ein Fehler (offline, Limit) darf beim nächsten Öffnen
            // erneut versucht werden.
            if (info !is DomainInfo.Unavailable || info.notFound) domainCache[domain] = info
            if (_domainInfo.value?.domain == domain) _domainInfo.value = info
        }
    }

    fun clearDomainInfo() {
        _domainInfo.value = null
    }

    // ---- Community-Kommentare ----

    /** Ob Berichte Stimmen und Kommentare zeigen (Einstellung, Default an). */
    val showCommunity: StateFlow<Boolean> = prefsRepository.showCommunityFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun setShowCommunity(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepository.setShowCommunity(enabled) }
    }

    // ---- Farben ----

    /** Null, bis die Einstellung gelesen ist: So blitzt beim Start nie die falsche Palette auf. */
    val wallpaperColors: StateFlow<Boolean?> = prefsRepository.wallpaperColorsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val showColorNotice: StateFlow<Boolean> = prefsRepository.colorNoticePendingFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    /** Null, bis die Einstellung gelesen ist, aus demselben Grund. */
    val wording: StateFlow<Wording?> = prefsRepository.wordingFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setWording(value: Wording) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepository.setWording(value) }
    }

    /** Ob der Bericht zeigen soll, dass sich der Ring abtasten lässt: genau einmal. */
    val showRingHint: StateFlow<Boolean> = prefsRepository.ringHintSeenFlow
        .map { !it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun markRingHintSeen() {
        viewModelScope.launch(Dispatchers.IO) { prefsRepository.markRingHintSeen() }
    }

    fun setWallpaperColors(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepository.setWallpaperColors(enabled) }
    }

    fun dismissColorNotice() {
        viewModelScope.launch(Dispatchers.IO) { prefsRepository.dismissColorNotice() }
    }

    /** Kommentare je Bericht-ID, für die laufende Sitzung. */
    private val _comments = MutableStateFlow<Map<String, CommentsInfo>>(emptyMap())
    val comments: StateFlow<Map<String, CommentsInfo>> = _comments.asStateFlow()

    /** Auf Knopfdruck: eine Anfrage für die neuesten Kommentare. */
    fun loadComments(report: FileReportResponse) {
        val id = report.data.id
        if (_comments.value[id] is CommentsInfo.Loading) return
        _comments.update { it + (id to CommentsInfo.Loading) }
        viewModelScope.launch {
            val key = prefsRepository.apiKeyFlow.first()?.takeIf(String::isNotBlank)
            val info: CommentsInfo = if (key == null) CommentsInfo.Failed else withContext(Dispatchers.IO) {
                vtRepository.getComments(key, id, isUrl = report.data.attributes.url != null, limit = CommentsInfo.PAGE_SIZE)
            }.fold(onSuccess = { CommentsInfo.Ready(it) }, onFailure = { CommentsInfo.Failed })
            _comments.update { it + (id to info) }
        }
    }

    /** Welche App gerade einzeln geprüft wird (für die Übernahme ins Ergebnis). */
    private var pendingSingleCheck: InstalledApp? = null

    /** Zu welcher App der letzte Scan gehörte, für einen neuen Versuch nach einem Fehler. */
    private var lastSingleCheck: InstalledApp? = null

    fun updateClipboardUrl(url: String?) {
        _clipboardUrl.value = url
    }

    fun saveApiKey(key: String) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.saveApiKey(key)
        }
    }

    fun setShowHelp(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.setShowHelp(enabled)
        }
    }

    fun setAskBeforeUpload(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.setAskBeforeUpload(enabled)
        }
    }

    fun resetState() = scanManager.acknowledge()

    private var announced: FileReportResponse? = null

    /**
     * Ob das Urteil jetzt verkündet werden darf: nur nach einem neuen Scan und je Bericht
     * einmal. Nach einer Drehung ist es schon bekannt und steht sofort da.
     */
    fun claimAnnouncement(state: DashboardState.Success): Boolean {
        if (!state.isNew || announced === state.report) return false
        announced = state.report
        return true
    }

    /** Upload dieser einen Datei freigeben bzw. ablehnen. */
    fun confirmUpload() = scanManager.confirmUpload()

    fun declineUpload() = scanManager.declineUpload()

    /** Ein Link. False, wenn schon ein Scan läuft; dessen Zuordnung zu einer App bleibt dann stehen. */
    fun scanUrl(url: String): Boolean {
        if (scanManager.isBusy) return false
        forgetSingleCheck()
        scanManager.scanUrl(url)
        return true
    }

    /** False, wenn schon ein Scan läuft: Sonst landete dessen Ergebnis bei dieser App. */
    fun scanApp(app: InstalledApp): Boolean {
        if (scanManager.isBusy) return false
        pendingSingleCheck = app
        lastSingleCheck = app
        scanManager.scanApp(app.apkFile, app.name, isSystemApp = app.isSystem)
        return true
    }

    /** Sammellauf über alle sichtbaren Nicht-System-Apps. */
    fun checkAllHashes() = appCheckManager.checkAll(appList.value.appsOrEmpty)

    /** Liste neu einlesen, etwa nachdem eine App installiert oder entfernt wurde. */
    fun refreshApps() {
        refreshTrigger.value++
    }

    fun setHideWebApks(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.setHideWebApks(enabled)
        }
    }

    fun cancelBulkCheck() = appCheckManager.cancel()

    fun acknowledgeBulkCheck() = appCheckManager.acknowledge()

    fun setShowSystemApps(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.setShowSystemApps(enabled)
        }
    }

    /** Eine Datei, ausgewählt oder aus dem Teilen-Menü. False, wenn schon ein Scan läuft. */
    fun scanUri(uri: Uri, isShared: Boolean = false): Boolean {
        if (scanManager.isBusy) return false
        forgetSingleCheck()
        scanManager.scanUri(uri, isShared)
        return true
    }

    /** Sonst landete das Ergebnis eines Links bei der zuletzt abgelehnten App. */
    private fun forgetSingleCheck() {
        pendingSingleCheck = null
        lastSingleCheck = null
    }

    fun cancelScan() = scanManager.cancel()

    fun retryScan() {
        pendingSingleCheck = lastSingleCheck
        scanManager.retry()
    }

    fun toggleSave(report: FileReportResponse, label: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            val id = report.data.id
            if (id in deleted.value) deletion?.await()
            savedScansRepository.toggle(savedScanFrom(report, labelOverride = label))
            deleted.update { it - id }
        }
    }

    /** Öffnet einen gespeicherten Scan erneut – die Daten werden dabei automatisch aktualisiert. */
    fun openSavedScan(saved: SavedScan): Boolean {
        if (scanManager.isBusy) return false
        forgetSingleCheck()
        scanManager.openSaved(saved)
        return true
    }

    /** Die Stelle des zuletzt Gelöschten, für „Undo“. */
    private var deletion: Deferred<Int>? = null

    fun deleteSavedScan(saved: SavedScan) {
        val before = deletion
        deleted.update { it + saved.id }
        deletion = viewModelScope.async(Dispatchers.IO) {
            before?.await()
            savedScansRepository.remove(saved.id)
        }
    }

    /** Bringt den zuletzt gelöschten Bericht vollständig an seinen Platz zurück. */
    fun restoreSavedScan(saved: SavedScan) {
        val removed = deletion ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val index = removed.await()
            if (index >= 0) savedScansRepository.restore(saved, index)
            deleted.update { it - saved.id }
        }
    }

    private fun ScanState.toDashboardState(): DashboardState = when (this) {
        ScanState.Idle -> DashboardState.Idle
        is ScanState.Running -> DashboardState.Loading(
            phase = phase,
            progress = progress,
            startedAt = startedAt,
            label = label
        )
        is ScanState.Success -> DashboardState.Success(report, label, isNew, refresh)
        is ScanState.Error -> DashboardState.Error(message, label, limit)
        is ScanState.Cancelled -> DashboardState.Cancelled(label, stage)
        is ScanState.UploadConsent -> DashboardState.UploadConsent(
            label = label,
            sizeBytes = sizeBytes,
            isInstalledApp = subject == UploadSubject.INSTALLED_APP
        )
    }
}
