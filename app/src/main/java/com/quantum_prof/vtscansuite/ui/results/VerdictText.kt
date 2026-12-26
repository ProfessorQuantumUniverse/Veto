// ui/results/VerdictText.kt
package com.quantum_prof.vtscansuite.ui.results

import android.content.res.Resources
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.ui.components.votering.VoteTally

/**
 * Das Urteil in Worten, für Bericht und Benachrichtigung dieselben. Die [answer] steht im
 * Ring, der [headline] darunter wiederholt sie nicht, sondern ordnet sie ein.
 */
data class VerdictText(val answer: String, val headline: String, val detail: String? = null) {
    val title: String get() = answer.replace('\n', ' ')
}

fun verdictText(res: Resources, tally: VoteTally): VerdictText = when {
    tally.vetoes == 1 -> VerdictText(
        answer = res.getQuantityString(R.plurals.ring_answer_vetoes, 1, 1),
        headline = res.getString(R.string.verdict_no_objection_of, tally.clear, tally.total),
        detail = res.getString(R.string.verdict_false_alarm)
    )
    tally.vetoes > 1 -> VerdictText(
        answer = res.getQuantityString(R.plurals.ring_answer_vetoes, tally.vetoes, tally.vetoes),
        headline = res.getString(R.string.verdict_do_not_open),
        detail = res.getString(R.string.verdict_no_objection_of, tally.clear, tally.total)
    )
    tally.doubts > 0 -> VerdictText(
        answer = res.getString(R.string.ring_answer_doubts),
        headline = res.getQuantityString(R.plurals.verdict_doubts, tally.doubts, tally.doubts),
        detail = res.getString(R.string.verdict_no_objection_of, tally.clear, tally.total)
    )
    tally.total > 0 -> VerdictText(
        answer = res.getString(R.string.ring_answer_clear),
        headline = res.getQuantityString(R.plurals.verdict_no_objection, tally.total, tally.total)
    )
    else -> VerdictText(
        answer = res.getString(R.string.ring_answer_unknown),
        headline = res.getString(R.string.verdict_unknown)
    )
}
