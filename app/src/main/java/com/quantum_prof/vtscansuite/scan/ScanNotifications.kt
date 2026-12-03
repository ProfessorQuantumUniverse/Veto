// scan/ScanNotifications.kt
package com.quantum_prof.vtscansuite.scan

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.quantum_prof.vtscansuite.MainActivity
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase

object ScanNotifications {
    const val CHANNEL_PROGRESS = "scan_progress"
    const val CHANNEL_RESULT = "scan_result"
    const val ONGOING_ID = 1001
    const val RESULT_ID = 1002
    const val APP_CHECK_ID = 1003
    const val BULK_RESULT_ID = 1004
    const val UPLOAD_ID = 1005
    const val UPLOAD_RESULT_ID = 1006

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_PROGRESS, context.getString(R.string.notif_channel_progress), NotificationManager.IMPORTANCE_LOW)
                .apply { description = context.getString(R.string.notif_channel_progress_desc) }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_RESULT, context.getString(R.string.notif_channel_result), NotificationManager.IMPORTANCE_HIGH)
                .apply { description = context.getString(R.string.notif_channel_result_desc) }
        )
    }

    fun buildOngoing(context: Context, phase: ScanPhase?, progress: Float?, label: String): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_scan_notification)
            .setContentTitle(phaseTitle(context, phase))
            .setContentText(if (label.isBlank()) context.getString(R.string.notif_scan_in_progress) else label)
            .setOngoing(true)
            .setLocalOnly(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent(context, requestCode = 0))
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        if (progress != null) {
            builder.setProgress(100, (progress * 100).toInt().coerceIn(0, 100), false)
        } else {
            builder.setProgress(0, 0, true)
        }
        return builder.build()
    }

    /**
     * Der Scan wartet auf die Upload-Zustimmung des Nutzers. Der Vordergrunddienst läuft
     * weiter, darf aber keinen laufenden Fortschritt vortäuschen.
     */
    fun buildAwaitingConsent(context: Context, label: String): Notification =
        NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_scan_notification)
            .setContentTitle(context.getString(R.string.notif_waiting_confirm))
            .setContentText(
                if (label.isBlank()) context.getString(R.string.notif_open_to_continue)
                else context.getString(R.string.notif_unknown_decide, label)
            )
            .setOngoing(true)
            .setLocalOnly(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent(context, requestCode = 0))
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()

    /**
     * Fortschritt des Sammellaufs. Läuft minutenlang, deshalb mit Abbrechen-Aktion und
     * ohne Ton. [state] ist null, solange noch kein Zustand vorliegt.
     *
     * Die App-Namen verraten, was auf dem Gerät installiert ist. Auf dem Sperrbildschirm
     * erscheint deshalb nur die öffentliche Fassung ohne Namen.
     */
    fun buildAppCheck(
        context: Context,
        state: BulkCheckState.Running?,
        stopIntent: PendingIntent
    ): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_scan_notification)
            .setContentTitle(context.getString(R.string.notif_checking_hashes))
            .setOngoing(true)
            .setLocalOnly(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent(context, requestCode = 2, openAppList = true))
            .addAction(0, context.getString(R.string.common_stop), stopIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (state == null || state.total <= 0) {
            return builder
                .setContentText(context.getString(R.string.notif_starting))
                .setProgress(0, 0, true)
                .setPublicVersion(publicAppCheck(context, context.getString(R.string.notif_starting), null, stopIntent))
                .build()
        }
        val counts = BulkCheckText.progress(context.asTextSource(), state)
        return builder
            .setContentText("$counts · ${state.currentApp}")
            .setProgress(state.total, state.done.coerceIn(0, state.total), false)
            .setPublicVersion(publicAppCheck(context, counts, state, stopIntent))
            .build()
    }

    private fun publicAppCheck(
        context: Context,
        text: String,
        state: BulkCheckState.Running?,
        stopIntent: PendingIntent
    ): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_scan_notification)
            .setContentTitle(context.getString(R.string.notif_checking_hashes))
            .setContentText(text)
            .setOngoing(true)
            .setLocalOnly(true)
            .setOnlyAlertOnce(true)
            .addAction(0, context.getString(R.string.common_stop), stopIntent)
        if (state != null && state.total > 0) {
            builder.setProgress(state.total, state.done.coerceIn(0, state.total), false)
        } else {
            builder.setProgress(0, 0, true)
        }
        return builder.build()
    }

    /**
     * Abschluss eines Sammellaufs, auch wenn er vorzeitig endete. Ein eigener Eintrag, damit
     * er nicht mit der Meldung eines Einzelscans kollidiert.
     */
    fun showBulkResult(context: Context, state: BulkCheckState.Finished) {
        val text = BulkCheckText.summary(context.asTextSource(), state)
        val notif = NotificationCompat.Builder(context, CHANNEL_RESULT)
            .setSmallIcon(R.drawable.ic_scan_notification)
            .setContentTitle(BulkCheckText.title(context.asTextSource(), state.reason))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(context, requestCode = 3, openAppList = true))
            .build()
        try {
            NotificationManagerCompat.from(context).notify(BULK_RESULT_ID, notif)
        } catch (_: SecurityException) {
            // Benachrichtigungen verweigert: der Lauf ist trotzdem fertig, in der App steht das Ergebnis.
        }
    }
    /**
     * Fortschritt des Upload-Stapels. Eigener Titel und eigene Id, damit er sich klar von der
     * Hash-Prüfung unterscheidet. Ohne App-Namen, auch nicht in der Sperrbildschirm-Fassung.
     */
    fun buildUpload(
        context: Context,
        state: UploadQueueState.Running?,
        stopIntent: PendingIntent
    ): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_scan_notification)
            .setContentTitle(context.getString(R.string.notif_uploading_apps))
            .setOngoing(true)
            .setLocalOnly(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent(context, requestCode = 4, openAppList = true))
            .addAction(0, context.getString(R.string.common_stop), stopIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (state == null || state.total <= 0) {
            return builder.setContentText(context.getString(R.string.notif_starting)).setProgress(0, 0, true).build()
        }
        return builder
            .setContentText(UploadText.progress(context.asTextSource(), state))
            .setProgress(state.total, state.resolved.coerceIn(0, state.total), false)
            .build()
    }

    /** Abschluss des Upload-Stapels. Sagt auch, dass noch kein Urteil vorliegt. */
    fun showUploadResult(context: Context, state: UploadQueueState.Finished) {
        val text = UploadText.summary(context.asTextSource(), state)
        val notif = NotificationCompat.Builder(context, CHANNEL_RESULT)
            .setSmallIcon(R.drawable.ic_scan_notification)
            .setContentTitle(UploadText.title(context.asTextSource(), state.reason))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(context, requestCode = 5, openAppList = true))
            .build()
        try {
            NotificationManagerCompat.from(context).notify(UPLOAD_RESULT_ID, notif)
        } catch (_: SecurityException) {
            // Benachrichtigungen verweigert: das Ergebnis steht in der App.
        }
    }
    fun showResult(context: Context, title: String, text: String) {
        val notif = NotificationCompat.Builder(context, CHANNEL_RESULT)
            .setSmallIcon(R.drawable.ic_scan_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(context, requestCode = 1))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(RESULT_ID, notif) }
    }

    fun cancelResult(context: Context) {
        runCatching {
            val manager = NotificationManagerCompat.from(context)
            manager.cancel(RESULT_ID)
            manager.cancel(BULK_RESULT_ID)
            manager.cancel(UPLOAD_RESULT_ID)
        }
    }

    private fun phaseTitle(context: Context, phase: ScanPhase?): String = when (phase) {
        ScanPhase.UPLOADING -> context.getString(R.string.notif_phase_uploading)
        ScanPhase.SUBMITTING -> context.getString(R.string.notif_phase_submitting)
        ScanPhase.ANALYZING -> context.getString(R.string.notif_phase_analyzing)
        ScanPhase.FETCHING -> context.getString(R.string.notif_phase_fetching)
        else -> context.getString(R.string.notif_phase_scanning)
    }

    private fun openAppIntent(
        context: Context,
        requestCode: Int,
        openAppList: Boolean = false
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openAppList) putExtra(MainActivity.EXTRA_OPEN_APP_LIST, true)
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
