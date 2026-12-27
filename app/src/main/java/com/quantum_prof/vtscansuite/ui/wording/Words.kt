// ui/wording/Words.kt
package com.quantum_prof.vtscansuite.ui.wording

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalResources
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.model.AnalysisStats
import com.quantum_prof.vtscansuite.data.model.EngineResult
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.VoteTally

/** Wie Veto Ergebnisse benennt. Zahlen und Aussagen sind in beiden dieselben. */
enum class Wording {
    /** Vetos eigene Sprache: „3 vetoes. Best not to open this.“ */
    VETO,

    /** Klare Fachsprache: „3 detections. 3 of 67 engines flagged this as malicious.“ */
    DETECTION
}

val LocalWording = staticCompositionLocalOf { Wording.VETO }

/** Die Texte in der gewählten Sprache. */
@Composable
fun words(): Words {
    val res = LocalResources.current
    val wording = LocalWording.current
    return remember(res, wording) { Words(res, wording) }
}

/**
 * Das Urteil in Worten, für Bericht und Benachrichtigung dieselben. Die [answer] steht im
 * Ring, die [headline] darunter wiederholt sie nicht, sondern ordnet sie ein.
 */
data class VerdictText(val answer: String, val headline: String, val detail: String? = null) {
    val title: String get() = answer.replace('\n', ' ')
}

/**
 * Alle Texte, die ein Urteil benennen, an einer Stelle: Bildschirme, Benachrichtigungen,
 * geteilter Text und TalkBack fragen hier und kennen die [Wording] selbst nicht.
 */
class Words(private val res: Resources, private val wording: Wording) {

    private fun text(@StringRes veto: Int, @StringRes detection: Int, vararg args: Any): String =
        res.getString(if (wording == Wording.VETO) veto else detection, *args)

    private fun count(@PluralsRes veto: Int, @PluralsRes detection: Int, n: Int): String =
        res.getQuantityString(if (wording == Wording.VETO) veto else detection, n, n)

    // ---- Urteil ----

    fun verdict(tally: VoteTally): VerdictText {
        val answer = when {
            tally.vetoes > 0 -> count(R.plurals.veto_answer_flagged, R.plurals.detection_answer_flagged, tally.vetoes)
            tally.doubts > 0 ->
                count(R.plurals.veto_answer_suspicious, R.plurals.detection_answer_suspicious, tally.doubts)
            tally.total > 0 -> text(R.string.veto_answer_clear, R.string.detection_answer_clear)
            else -> text(R.string.veto_answer_unknown, R.string.detection_answer_unknown)
        }
        val (headline, detail) = when {
            tally.total == 0 -> text(R.string.veto_text_unknown, R.string.detection_text_unknown) to null
            tally.vetoes == 0 && tally.doubts == 0 ->
                count(R.plurals.veto_text_clear, R.plurals.detection_text_clear, tally.total) to null
            wording == Wording.VETO -> vetoSentences(tally)
            else -> detectionSentences(tally)
        }
        return VerdictText(answer, headline, detail)
    }

    private fun vetoSentences(tally: VoteTally): Pair<String, String> {
        val others = res.getString(R.string.veto_no_objection_of, tally.clear, tally.total)
        return when {
            tally.vetoes == 1 -> others to res.getString(R.string.veto_false_alarm)
            tally.vetoes > 1 -> res.getString(R.string.veto_do_not_open) to others
            else -> res.getQuantityString(R.plurals.veto_text_suspicious, tally.doubts, tally.doubts) to others
        }
    }

    private fun detectionSentences(tally: VoteTally): Pair<String, String?> {
        val suspicious = res.getString(R.string.detection_suspicious_of, tally.doubts, tally.total)
        if (tally.vetoes == 0) return suspicious to null
        val detail = listOfNotNull(
            suspicious.takeIf { tally.doubts > 0 },
            res.getString(R.string.detection_false_alarm).takeIf { tally.vetoes == 1 }
        )
        return res.getString(R.string.detection_malicious_of, tally.vetoes, tally.total) to
            detail.joinToString(" ").ifEmpty { null }
    }

    /** „3 vetoes“, für Listen und Überschriften. */
    fun short(vetoes: Int, doubts: Int, total: Int): String = when {
        vetoes > 0 -> count(R.plurals.veto_short_flagged, R.plurals.detection_short_flagged, vetoes)
        doubts > 0 -> count(R.plurals.veto_short_suspicious, R.plurals.detection_short_suspicious, doubts)
        total > 0 -> text(R.string.veto_short_clear, R.string.detection_short_clear)
        else -> text(R.string.veto_short_unknown, R.string.detection_short_unknown)
    }

    fun short(tally: VoteTally) = short(tally.vetoes, tally.doubts, tally.total)

    /** Der Ring als ein Satz für TalkBack: „67 engines, 3 vetoes, 5 abstained.“ */
    fun spokenRing(tally: VoteTally): String = buildList {
        if (tally.total == 0) {
            add(short(tally))
        } else {
            add(res.getQuantityString(R.plurals.ring_a11y_engines, tally.total, tally.total))
            add(
                if (tally.vetoes > 0) short(tally)
                else text(R.string.veto_a11y_clear, R.string.detection_a11y_clear)
            )
            if (tally.doubts > 0) add(res.getString(R.string.ring_a11y_suspicious, tally.doubts))
        }
        if (tally.abstained > 0) add(text(R.string.veto_a11y_abstained, R.string.detection_a11y_abstained, tally.abstained))
    }.joinToString(", ", postfix = ".")

    // ---- Bericht ----

    /** Was eine einzelne Engine gesagt hat. Ihr eigener Fund geht vor. */
    fun engine(engine: EngineResult): String = engine.result?.takeIf { it.isNotBlank() } ?: when (engine.category) {
        "malicious" -> text(R.string.veto_engine_flagged, R.string.detection_engine_flagged)
        "suspicious" -> text(R.string.veto_engine_suspicious, R.string.detection_engine_suspicious)
        "harmless" -> text(R.string.veto_engine_harmless, R.string.detection_engine_harmless)
        "undetected" -> text(R.string.veto_engine_undetected, R.string.detection_engine_undetected)
        "type-unsupported" -> res.getString(R.string.engine_unsupported)
        "timeout", "confirmed-timeout" -> res.getString(R.string.engine_timeout)
        "failure" -> res.getString(R.string.engine_failure)
        else -> res.getString(R.string.engine_no_result)
    }

    /** Was zu tun ist, wenn das Urteil es nicht schon selbst sagt. */
    fun advice(tally: VoteTally): String? = when {
        tally.total == 0 -> res.getString(R.string.report_advice_unknown)
        tally.vetoes > 1 -> res.getString(R.string.report_advice_flagged).takeIf { wording == Wording.DETECTION }
        tally.vetoes + tally.doubts > 0 -> res.getString(R.string.report_advice_unsure)
        else -> res.getString(R.string.report_advice_clear)
    }

    /** Der Sammelname von VirusTotal, etwa „trojan.androidos/hiddad“. */
    fun knownAs(label: String) = text(R.string.veto_known_as, R.string.detection_known_as, label)

    val objectionsTitle get() = text(R.string.veto_objections_title, R.string.detection_objections_title)

    /** „3 vetoes, 1 doubt“ */
    fun objectionsText(tally: VoteTally): String = listOfNotNull(
        short(tally.vetoes, 0, 1).takeIf { tally.vetoes > 0 },
        short(0, tally.doubts, 1).takeIf { tally.doubts > 0 }
    ).joinToString(", ")

    val votesHelp get() = text(R.string.veto_votes_help, R.string.detection_votes_help)

    /** Wie eine Stimme unter dem Balken heißt, ohne Zahl davor. */
    fun legend(vote: Vote, n: Int): String = when (vote) {
        Vote.VETO -> count(R.plurals.veto_legend_flagged, R.plurals.detection_legend_flagged, n)
        Vote.DOUBT -> count(R.plurals.veto_legend_suspicious, R.plurals.detection_legend_suspicious, n)
        Vote.CLEAR -> text(R.string.veto_legend_harmless, R.string.detection_legend_harmless)
        Vote.UNDETECTED -> text(R.string.veto_legend_undetected, R.string.detection_legend_undetected)
        Vote.ABSTAINED, Vote.OPEN -> text(R.string.veto_legend_abstained, R.string.detection_legend_abstained)
    }

    /** Warum Engines nichts gesagt haben: „Can’t check this kind of file: 3 · Took too long: 2“ */
    fun abstentions(stats: AnalysisStats): String = listOf(
        text(R.string.veto_abstained_type, R.string.detection_abstained_type) to stats.typeUnsupported,
        text(R.string.veto_abstained_timeout, R.string.detection_abstained_timeout) to stats.timeout + stats.confirmedTimeout,
        text(R.string.veto_abstained_failure, R.string.detection_abstained_failure) to stats.failure
    ).filter { it.second > 0 }.joinToString(" \u00b7 ") { (why, n) -> "$why: $n" }

    val threatTitle get() = text(R.string.veto_threat_title, R.string.detection_threat_title)
    val threatLabel get() = text(R.string.veto_threat_label, R.string.detection_threat_label)
    val threatKinds get() = text(R.string.veto_threat_kinds, R.string.detection_threat_kinds)
    val threatNames get() = text(R.string.veto_threat_names, R.string.detection_threat_names)

    val ringHint get() = text(R.string.veto_ring_hint, R.string.detection_ring_hint)
    val overviewTitle get() = text(R.string.veto_overview_title, R.string.detection_overview_title)
    fun overviewText(total: Int) = count(R.plurals.veto_overview_text, R.plurals.detection_overview_text, total)
    val refreshing get() = text(R.string.veto_refreshing, R.string.detection_refreshing)

    // ---- Apps ----

    val appsClear get() = text(R.string.veto_apps_clear, R.string.detection_apps_clear)
    fun appsFlagged(n: Int) = text(R.string.veto_apps_flagged, R.string.detection_apps_flagged, n)
    fun appsSuspicious(n: Int) = text(R.string.veto_apps_suspicious, R.string.detection_apps_suspicious, n)

    /** Vetos und Verdachtsfälle zusammen, wie der Sammellauf sie zählt. */
    fun appsRaised(n: Int) = text(R.string.veto_apps_raised, R.string.detection_apps_raised, n)

    /** Name des Filters für Apps mit diesem Ergebnis; null ist „alle“. */
    fun filter(vote: Vote?): String = when (vote) {
        null -> res.getString(R.string.filter_all)
        Vote.VETO -> text(R.string.veto_filter_flagged, R.string.detection_filter_flagged)
        Vote.DOUBT -> text(R.string.veto_filter_suspicious, R.string.detection_filter_suspicious)
        Vote.CLEAR, Vote.UNDETECTED -> text(R.string.veto_short_clear, R.string.detection_short_clear)
        Vote.ABSTAINED -> res.getString(R.string.filter_unknown)
        Vote.OPEN -> res.getString(R.string.filter_unchecked)
    }

    fun emptyFilter(vote: Vote?): String = when (vote) {
        null -> res.getString(R.string.apps_empty)
        Vote.VETO -> text(R.string.veto_empty_flagged, R.string.detection_empty_flagged)
        Vote.DOUBT -> text(R.string.veto_empty_suspicious, R.string.detection_empty_suspicious)
        Vote.CLEAR, Vote.UNDETECTED -> text(R.string.veto_empty_clear, R.string.detection_empty_clear)
        Vote.ABSTAINED -> res.getString(R.string.apps_empty_unknown)
        Vote.OPEN -> res.getString(R.string.apps_empty_unchecked)
    }

    /** Was vor dem Deinstallieren zu bedenken ist, wenn höchstens eine Engine ein Veto hat; sonst null. */
    fun uninstallCaution(vetoes: Int): String? = when (vetoes) {
        0 -> text(R.string.veto_uninstall_doubt, R.string.detection_uninstall_doubt)
        1 -> text(R.string.veto_uninstall_single, R.string.detection_uninstall_single)
        else -> null
    }

    val savedEmpty get() = text(R.string.veto_saved_empty, R.string.detection_saved_empty)

    // ---- Scan-Fenster ----

    val scanBusy get() = text(R.string.veto_scan_busy, R.string.detection_scan_busy)

    fun phase(phase: ScanPhase): String = when (phase) {
        ScanPhase.CHECKING -> text(R.string.veto_scan_checking, R.string.detection_scan_checking)
        ScanPhase.UPLOADING -> res.getString(R.string.scan_uploading)
        ScanPhase.SUBMITTING -> res.getString(R.string.scan_submitting)
        ScanPhase.ANALYZING -> text(R.string.veto_scan_analyzing, R.string.detection_scan_analyzing)
        ScanPhase.FETCHING -> text(R.string.veto_scan_fetching, R.string.detection_scan_fetching)
    }

    val analyzingText get() = text(R.string.veto_scan_analyzing_text, R.string.detection_scan_analyzing_text)
    val uploadTitle get() = text(R.string.veto_upload_title, R.string.detection_upload_title)
    val limitAnswer get() = text(R.string.veto_limit_answer, R.string.detection_limit_answer)
    val limitTitle get() = text(R.string.veto_limit_title, R.string.detection_limit_title)
    val limitDayAnswer get() = text(R.string.veto_limit_day_answer, R.string.detection_limit_day_answer)
    val limitDay get() = text(R.string.veto_limit_day, R.string.detection_limit_day)
}
