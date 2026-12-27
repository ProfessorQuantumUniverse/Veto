// ui/dashboard/AppRing.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import com.quantum_prof.vtscansuite.data.model.AnalysisStats
import com.quantum_prof.vtscansuite.data.model.AppScanOutcome
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.ui.components.votering.Ballot
import com.quantum_prof.vtscansuite.ui.components.votering.OPEN_SEATS
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsFrom
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
import com.quantum_prof.vtscansuite.ui.components.votering.condense

/**
 * Der Ring der installierten Apps: Hier ist jedes Segment eine App, nicht eine Engine.
 * System-Apps zählen nicht mit, weil sie nie Teil der Sammelprüfung sind.
 */
data class AppRingState(
    val ballots: List<Ballot>,
    val apps: Int,
    val checked: Int,
    val unknown: Int,
    val vetoes: Int,
    val doubts: Int
) {
    /** Mehr Apps als Plätze: Dann zeigt der gefüllte Teil des Rings den Anteil der geprüften. */
    val isGrouped: Boolean get() = apps > ballots.size

    /** Noch nicht geprüft, also Arbeit für einen Sammellauf. */
    val pending: Int get() = apps - checked

    companion object {
        const val MAX_SEGMENTS = 72
    }
}

/** Der gemerkte Eintrag, sofern er noch zur installierten Fassung passt. */
fun Map<String, AppScanRecord>.currentFor(app: InstalledApp): AppScanRecord? =
    this[app.packageName]?.takeIf { it.matches(app.versionCode, app.apkSize) }

/** VirusTotal kennt die App nicht, oder hat zu ihr noch keine einzige Stimme. */
val AppScanRecord.hasNoVotes: Boolean
    get() = outcome == AppScanOutcome.UNKNOWN || total == 0

/** Das Ergebnis einer App als eine Stimme. Danach richten sich Ring, Liste und Filter. */
fun voteOf(record: AppScanRecord?): Vote = when {
    record == null -> Vote.OPEN
    record.malicious > 0 -> Vote.VETO
    record.suspicious > 0 -> Vote.DOUBT
    record.hasNoVotes -> Vote.ABSTAINED
    else -> Vote.CLEAR
}

/** Filter über der App-Liste. Jede App liegt außer in [ALL] in genau einem. */
enum class AppFilter(val vote: Vote?) {
    ALL(null),
    VETOES(Vote.VETO),
    CLEAR(Vote.CLEAR),
    DOUBTS(Vote.DOUBT),
    UNKNOWN(Vote.ABSTAINED),
    UNCHECKED(Vote.OPEN);

    fun accepts(record: AppScanRecord?): Boolean = vote == null || vote == voteOf(record)
}

/** Der Ring einer App. Alte Einträge kennen nur Summen, dann entsteht er aus diesen. */
fun ballotsOf(record: AppScanRecord?): List<Ballot> = when (voteOf(record)) {
    Vote.OPEN -> List(OPEN_SEATS) { Ballot("", Vote.OPEN) }
    Vote.ABSTAINED -> List(OPEN_SEATS) { Ballot("", Vote.ABSTAINED) }
    else -> record!!.votes?.let(::ballotsFrom)
        ?: ballotsOf(
            emptyList(),
            AnalysisStats(
                malicious = record.malicious,
                suspicious = record.suspicious,
                undetected = (record.total - record.flagged).coerceAtLeast(0)
            )
        )
}

fun appRingOf(apps: List<InstalledApp>, records: Map<String, AppScanRecord>): AppRingState {
    val votes = apps
        .filterNot { it.isSystem }
        .sortedWith(compareBy({ it.name.lowercase() }, { it.packageName }))
        .map { voteOf(records.currentFor(it)) }
    return AppRingState(
        ballots = seatsOf(votes).map { Ballot("", it) },
        apps = votes.size,
        checked = votes.count { it != Vote.OPEN },
        unknown = votes.count { it == Vote.ABSTAINED },
        vetoes = votes.count { it == Vote.VETO },
        doubts = votes.count { it == Vote.DOUBT }
    )
}

/**
 * Bis zu 72 Apps hat jede ihren Platz. Darüber füllt sich der Ring von oben im Uhrzeigersinn,
 * so weit wie der Anteil geprüfter Apps. Der gefüllte Teil fasst nur zusammen, was wirklich
 * geprüft ist, deshalb verschwindet darin auch ein einzelnes Veto nicht.
 */
private fun seatsOf(votes: List<Vote>): List<Vote> {
    val seats = AppRingState.MAX_SEGMENTS
    if (votes.size <= seats) return votes
    val checked = votes.filter { it != Vote.OPEN }
    // Aufgerundet, damit schon die erste App zu sehen ist. Voll ist der Ring erst mit der letzten.
    val filled = if (checked.size == votes.size) seats
    else ((checked.size * seats + votes.size - 1) / votes.size).coerceAtMost(seats - 1)
    return condense(checked, filled) + List(seats - filled) { Vote.OPEN }
}
