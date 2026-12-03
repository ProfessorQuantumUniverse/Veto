// scan/BulkRunTally.kt
package com.quantum_prof.vtscansuite.scan

import com.quantum_prof.vtscansuite.R

/** Ergebnis einer einzelnen Hash-Prüfung. */
/** [BUDGET_EXHAUSTED]: das lokale Tageskontingent war aufgebraucht, die Anfrage ging nicht raus. */
internal enum class CheckOutcome { KNOWN, FLAGGED, UNKNOWN, RATE_LIMITED, BUDGET_EXHAUSTED, FAILED }

/**
 * Die Buchführung eines Sammellaufs, frei von Android und Netzwerk, damit sie testbar ist.
 *
 * Eine App ist **erledigt**, sobald ihre Prüfung ein Ergebnis hat oder endgültig
 * fehlgeschlagen ist. Ein Rate-Limit erledigt sie nicht: die App bleibt offen und wird
 * beim nächsten Lauf erneut versucht. Der Nenner [total] steht zu Beginn fest.
 */
internal class BulkRunTally(val total: Int, val queued: Int) {
    var checked = 0
        private set
    var unknown = 0
        private set
    var flagged = 0
        private set
    var failed = 0
        private set

    val done: Int get() = checked + failed

    fun record(outcome: CheckOutcome) {
        when (outcome) {
            CheckOutcome.KNOWN -> checked++
            CheckOutcome.FLAGGED -> {
                checked++
                flagged++
            }

            CheckOutcome.UNKNOWN -> {
                checked++
                unknown++
            }

            CheckOutcome.FAILED -> failed++
            CheckOutcome.RATE_LIMITED, CheckOutcome.BUDGET_EXHAUSTED -> Unit
        }
    }

    fun running(currentApp: String) = BulkCheckState.Running(
        done = done,
        total = total,
        currentApp = currentApp,
        checked = checked,
        unknown = unknown,
        flagged = flagged,
        failed = failed,
        queued = queued
    )

    fun finished(reason: StopReason): BulkCheckState.Finished = running("").toFinished(reason)
}

/** Die Texte für Benachrichtigung und Abschluss, an einer Stelle und ohne Android. */
internal object BulkCheckText {

    /** "Checking 3 of 100", dazu bei weiteren Läufen, wie viele danach noch warten. */
    fun progress(text: TextSource, state: BulkCheckState.Running): String = buildString {
        append(text.get(R.string.bulk_progress, state.position, state.total))
        if (state.queued > 0) {
            append(" ")
            append(text.get(R.string.bulk_progress_queued, state.queued))
        }
    }

    fun title(text: TextSource, reason: StopReason): String = text.get(
        when (reason) {
            StopReason.COMPLETED -> R.string.bulk_title_completed
            StopReason.RUN_LIMIT -> R.string.bulk_title_run_limit
            StopReason.DAILY_LIMIT -> R.string.bulk_daily_limit
            StopReason.RATE_LIMITED -> R.string.bulk_rate_limited
            StopReason.NO_API_KEY -> R.string.bulk_no_key
            StopReason.CANCELLED -> R.string.bulk_title_cancelled
            StopReason.ERROR -> R.string.bulk_title_error
            StopReason.BUSY -> R.string.bulk_title_busy
        }
    )

    fun summary(text: TextSource, state: BulkCheckState.Finished): String = buildString {
        append(text.get(R.string.bulk_sum_checked, state.checked))
        if (state.unknown > 0) append(text.get(R.string.bulk_sum_unknown, state.unknown))
        if (state.flagged > 0) append(text.get(R.string.bulk_sum_flagged, state.flagged))
        if (state.failed > 0) append(text.plural(R.plurals.bulk_sum_failed, state.failed, state.failed))
        if (state.remainingApps > 0) append(text.get(R.string.bulk_sum_left, state.remainingApps))
        append(".")
    }
}