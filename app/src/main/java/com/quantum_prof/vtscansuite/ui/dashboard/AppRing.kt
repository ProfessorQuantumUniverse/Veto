// ui/dashboard/AppRing.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import com.quantum_prof.vtscansuite.data.model.AppScanOutcome
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.ui.components.votering.Ballot
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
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
    /** Mehr Apps als Plätze: Ein Segment steht dann für mehrere. */
    val isGrouped: Boolean get() = apps > ballots.size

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

fun appRingOf(apps: List<InstalledApp>, records: Map<String, AppScanRecord>): AppRingState {
    val votes = apps
        .filterNot { it.isSystem }
        .sortedWith(compareBy({ it.name.lowercase() }, { it.packageName }))
        .map { app ->
            val record = records.currentFor(app)
            when {
                record == null -> Vote.OPEN
                record.malicious > 0 -> Vote.VETO
                record.suspicious > 0 -> Vote.DOUBT
                record.hasNoVotes -> Vote.ABSTAINED
                else -> Vote.CLEAR
            }
        }
    return AppRingState(
        ballots = condense(votes, AppRingState.MAX_SEGMENTS).map { Ballot("", it) },
        apps = votes.size,
        checked = votes.count { it != Vote.OPEN },
        unknown = votes.count { it == Vote.ABSTAINED },
        vetoes = votes.count { it == Vote.VETO },
        doubts = votes.count { it == Vote.DOUBT }
    )
}
