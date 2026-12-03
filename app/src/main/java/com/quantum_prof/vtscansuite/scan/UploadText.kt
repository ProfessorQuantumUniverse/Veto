// scan/UploadText.kt
package com.quantum_prof.vtscansuite.scan

import com.quantum_prof.vtscansuite.R

/** Die Texte für Benachrichtigung und Abschluss des Upload-Stapels, ohne Android. */
internal object UploadText {

    /** Während des Laufs. Keine App-Namen: die Meldung kann auf dem Sperrbildschirm stehen. */
    fun progress(text: TextSource, state: UploadSnapshot): String =
        text.get(R.string.upload_notif_progress, (state.resolved + 1).coerceAtMost(state.total), state.total)

    fun title(text: TextSource, reason: UploadStopReason): String = text.get(
        when (reason) {
            UploadStopReason.COMPLETED -> R.string.upload_title_completed
            UploadStopReason.DAILY_LIMIT -> R.string.upload_title_daily_limit
            UploadStopReason.RATE_LIMITED -> R.string.upload_title_rate_limited
            UploadStopReason.AUTH_FAILED -> R.string.upload_title_auth_failed
            UploadStopReason.NO_API_KEY -> R.string.bulk_no_key
            UploadStopReason.CANCELLED -> R.string.upload_title_cancelled
            UploadStopReason.ERROR -> R.string.upload_title_error
            UploadStopReason.BUSY -> R.string.upload_title_busy
        }
    )

    /**
     * Sagt, was geschehen ist, und ausdrücklich, was noch nicht: "abgeschickt" ist weder eine
     * fertige Analyse noch ein Urteil.
     */
    fun summary(text: TextSource, state: UploadSnapshot): String = buildString {
        append(text.get(R.string.upload_sum_submitted, state.submitted))
        if (state.uncertain > 0) append(text.plural(R.plurals.upload_sum_uncertain, state.uncertain, state.uncertain))
        if (state.failed > 0) append(text.get(R.string.upload_sum_failed, state.failed))
        if (state.skipped > 0) append(text.get(R.string.upload_sum_skipped, state.skipped))
        if (state.cancelled > 0) append(text.get(R.string.upload_sum_cancelled, state.cancelled))
        if (state.pending > 0) append(text.get(R.string.upload_sum_pending, state.pending))
        append(".")
        if (state.submitted > 0 || state.uncertain > 0) {
            append(" ")
            append(text.get(R.string.upload_sum_no_verdict))
        }
    }
}
