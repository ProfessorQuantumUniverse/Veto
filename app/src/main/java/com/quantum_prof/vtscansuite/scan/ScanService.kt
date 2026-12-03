// scan/ScanService.kt
package com.quantum_prof.vtscansuite.scan

import com.quantum_prof.vtscansuite.R
import android.app.Notification
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ScanNotifications.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val initial = scanManager.state.value as? ScanState.Running
        startInForeground(initial?.phase, initial?.progress, initial?.label ?: scanManager.currentLabel)

        scope.launch {
            scanManager.state.collect { state ->
                when (state) {
                    is ScanState.Running -> updateOngoing(state)
                    // Der Scan wartet auf die Upload-Entscheidung: Dienst bleibt stehen,
                    // die Meldung sagt aber, worauf gewartet wird.
                    is ScanState.UploadConsent -> awaitConsent(state)
                    is ScanState.Success -> {
                        ScanNotifications.showResult(this@ScanService, resultTitle(state), resultText(state))
                        finish()
                    }
                    is ScanState.Error -> {
                        ScanNotifications.showResult(
                            this@ScanService,
                            getString(R.string.dash_scan_failed),
                            "${state.label}: ${ErrorText.localize(asTextSource(), state.message)}"
                        )
                        finish()
                    }
                    ScanState.Idle -> finish()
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

    private fun resultTitle(state: ScanState.Success): String {
        val stats = state.report.data.attributes.lastAnalysisStats
        // Kein Emoji, kein Gedankenstrich, und kein "clean": null Treffer ist eine Aussage
        // über die Engines, nicht über die Datei.
        return when {
            stats.malicious > 0 -> getString(R.string.verdict_threat)
            stats.suspicious > 0 -> getString(R.string.notif_suspicious_item)
            else -> getString(R.string.notif_scan_complete_none)
        }
    }

    private fun resultText(state: ScanState.Success): String {
        val stats = state.report.data.attributes.lastAnalysisStats
        val verdict = when {
            stats.malicious > 0 -> getString(R.string.notif_flag_malicious, stats.malicious, stats.total)
            stats.suspicious > 0 -> getString(R.string.notif_flag_suspicious, stats.suspicious, stats.total)
            else -> getString(R.string.notif_no_engine_threat)
        }
        return getString(R.string.notif_result_text, state.label, verdict)
    }

    private fun finish() {
        scope.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { scope.cancel() }
    }
}
