package com.quantum_prof.vtscansuite.ui.dashboard

import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.scan.CancelStage
import com.quantum_prof.vtscansuite.scan.RateLimit
import com.quantum_prof.vtscansuite.scan.Refresh

/**
 * Zustand der App-Liste. Das Aufbauen dauert spürbar, deshalb ist "wird geladen" ein
 * eigener Zustand – eine leere Liste bedeutet jetzt wirklich, dass nichts da ist.
 */
sealed interface AppListState {
    data object Loading : AppListState
    data class Ready(val apps: List<InstalledApp>) : AppListState
}

/** Die Apps, oder eine leere Liste solange noch geladen wird. */
val AppListState.appsOrEmpty: List<InstalledApp>
    get() = (this as? AppListState.Ready)?.apps ?: emptyList()

sealed interface DashboardState {
    object Idle : DashboardState
    /** progress == null bedeutet unbestimmt. */
    data class Loading(
        val phase: ScanPhase,
        val progress: Float? = null,
        val startedAt: Long = 0L,
        val label: String = ""
    ) : DashboardState
    /** [isNew]: frisch gescannt, das Urteil wird einmal verkündet. */
    data class Success(
        val report: FileReportResponse,
        val label: String = "",
        val isNew: Boolean = false,
        val refresh: Refresh = Refresh.DONE
    ) : DashboardState
    data class Error(val errorMsg: String, val label: String = "", val limit: RateLimit? = null) : DashboardState

    /** Vom Nutzer abgebrochen; [stage] sagt, was VirusTotal bis dahin schon hatte. */
    data class Cancelled(val label: String, val stage: CancelStage) : DashboardState

    /**
     * VirusTotal kennt die Datei nicht. Für eine Analyse müsste sie vollständig hochgeladen
     * werden – der Scan wartet auf die Entscheidung des Nutzers.
     */
    data class UploadConsent(
        val label: String,
        val sizeBytes: Long,
        val isInstalledApp: Boolean
    ) : DashboardState
}