// scan/ScanService.kt
package com.quantum_prof.vtscansuite.scan

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.MainActivity
import com.quantum_prof.vtscansuite.ui.components.votering.toTally
import com.quantum_prof.vtscansuite.ui.wording.Words
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Foreground-Service, der den Prozess während eines Scans am Leben hält
 * (auch wenn die App geschlossen wird) und Fortschritts- bzw. Ergebnis-Notifications zeigt.
 */
@AndroidEntryPoint
class ScanService : Service() {

    @Inject
    lateinit var scanManager: ScanManager

    @Inject
    lateinit var prefs: PrefsRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watching: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ScanNotifications.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val initial = scanManager.state.value as? ScanState.Running
        startInForeground(initial?.phase, initial?.progress, initial?.label ?: scanManager.currentLabel)

        // Ein zweiter Auftrag, bevor der erste ganz beendet ist, bekommt eine frische Beobachtung.
        watching?.cancel()
        watching = scope.launch {
            scanManager.state.collect { state ->
                when (state) {
                    is ScanState.Running -> updateOngoing(state)
                    // Der Scan wartet auf die Upload-Entscheidung: Dienst bleibt stehen,
                    // die Meldung sagt aber, worauf gewartet wird.
                    is ScanState.UploadConsent -> awaitConsent(state)
                    is ScanState.Success -> {
                        // In der offenen App verkündet der Bericht das Urteil, nicht die Meldung davor.
                        if (!MainActivity.isVisible) showVerdict(state)
                        finish(startId)
                    }
                    is ScanState.Error -> {
                        if (!MainActivity.isVisible) showError(state)
                        finish(startId)
                    }
                    is ScanState.Cancelled, ScanState.Idle -> finish(startId)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startInForeground(phase: ScanPhase?, progress: Float?, label: String) {
        val notification = ScanNotifications.buildOngoing(this, phase, progress, label)
        ServiceCompat.startForeground(
            this, ScanNotifications.ONGOING_ID, notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
    }

    private fun updateOngoing(state: ScanState.Running) {
        postOngoing(ScanNotifications.buildOngoing(this, state.phase, state.progress, state.label))
    }

    private fun awaitConsent(state: ScanState.UploadConsent) {
        postOngoing(ScanNotifications.buildAwaitingConsent(this, state.label))
    }

    /**
     * Einziger notify()-Aufruf des Dienstes. Eine verweigerte Notification-Berechtigung
     * darf den laufenden Scan nicht abbrechen, deshalb runCatching.
     */
    private fun postOngoing(notification: Notification) {
        runCatching {
            NotificationManagerCompat.from(this).notify(
                ScanNotifications.ONGOING_ID,
                notification
            )
        }
    }

    private suspend fun words() = Words(resources, prefs.wordingFlow.first())

    private suspend fun showError(state: ScanState.Error) {
        val limit = state.limit
        val title = when {
            limit == null -> getString(R.string.scan_failed)
            limit.isDaily -> words().limitDay
            else -> words().limitTitle
        }
        val text = when {
            limit == null -> state.message
            limit.isDaily -> getString(R.string.limit_day_text)
            else -> getString(R.string.limit_unknown)
        }
        ScanNotifications.showResult(this, title, "${state.label}: $text")
    }

    private suspend fun showVerdict(state: ScanState.Success) {
        val text = words().verdict(state.report.data.attributes.lastAnalysisStats.toTally())
        ScanNotifications.showResult(this, text.title, "${state.label}: ${text.headline}")
    }

    private fun finish(startId: Int) {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        // Nur diesen Auftrag beenden: Ein neuer, der schon unterwegs ist, hält den Dienst am Leben.
        stopSelf(startId)
        watching?.cancel()
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
