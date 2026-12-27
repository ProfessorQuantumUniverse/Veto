// ui/results/ReportCards.kt
package com.quantum_prof.vtscansuite.ui.results

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.model.AnalysisStats
import com.quantum_prof.vtscansuite.data.model.CommentData
import com.quantum_prof.vtscansuite.data.model.DomainAttributes
import com.quantum_prof.vtscansuite.data.model.PopularThreatClassification
import com.quantum_prof.vtscansuite.data.model.ReportAttributes
import com.quantum_prof.vtscansuite.data.model.ThreatCount
import com.quantum_prof.vtscansuite.data.model.Votes
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.ui.components.Balance
import com.quantum_prof.vtscansuite.ui.components.CopyableField
import com.quantum_prof.vtscansuite.ui.components.KeyValueRow
import com.quantum_prof.vtscansuite.ui.components.NumberTiles
import com.quantum_prof.vtscansuite.ui.components.Route
import com.quantum_prof.vtscansuite.ui.components.SectionCard
import com.quantum_prof.vtscansuite.ui.components.Share
import com.quantum_prof.vtscansuite.ui.components.ShareBars
import com.quantum_prof.vtscansuite.ui.components.Stop
import com.quantum_prof.vtscansuite.ui.components.TagFlow
import com.quantum_prof.vtscansuite.ui.components.gapHeight
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.VoteBar
import com.quantum_prof.vtscansuite.ui.components.votering.VoteMark
import com.quantum_prof.vtscansuite.ui.components.votering.toTally
import com.quantum_prof.vtscansuite.ui.theme.expressive
import com.quantum_prof.vtscansuite.ui.util.formatDay
import com.quantum_prof.vtscansuite.ui.util.formatEpochSeconds
import com.quantum_prof.vtscansuite.ui.util.formatFileSize
import com.quantum_prof.vtscansuite.ui.wording.words

/** Wie alle abgestimmt haben: ein Balken und was seine Teile bedeuten. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VotesCard(stats: AnalysisStats, detailed: Boolean) {
    val words = words()
    val tally = stats.toTally()
    val counts = listOf(
        Vote.VETO to stats.malicious, Vote.DOUBT to stats.suspicious, Vote.CLEAR to stats.harmless,
        Vote.UNDETECTED to stats.undetected, Vote.ABSTAINED to tally.abstained
    )
    SectionCard(
        title = words.overviewTitle,
        subtitle = words.overviewText(stats.total),
        icon = Icons.Default.HowToVote,
        help = words.votesHelp
    ) {
        VoteBar(counts)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // „0 vetoes“ steht immer da: Danach sucht man zuerst.
            counts.filter { (vote, n) -> n > 0 || vote == Vote.VETO }.forEach { (vote, n) ->
                Row(
                    Modifier.semantics(mergeDescendants = true) {},
                    Arrangement.spacedBy(7.dp),
                    Alignment.Bottom
                ) {
                    VoteMark(vote)
                    Text("$n", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(
                        words.legend(vote, n),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (detailed && tally.abstained > 0) {
            Text(
                words.abstentions(stats),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Das verständlichste Warnzeichen bei Phishing: Die Seite gibt sich als jemand anderes aus. */
@Composable
internal fun ImitationCard(imitations: List<Imitation>) {
    val e = MaterialTheme.expressive
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = e.warningContainer.copy(alpha = 0.55f)
    ) {
        Row(
            Modifier.padding(20.dp).semantics(mergeDescendants = true) {},
            Arrangement.spacedBy(14.dp)
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = e.warning)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.report_imitates, imitations.joinToString(", ") { it.brand }),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(
                        R.string.report_imitates_text,
                        imitations.flatMap { it.engines }.distinct().joinToString(", ")
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Wie die Engines die Bedrohung nennen. Namen und Zahlen stammen von VirusTotal. */
@Composable
internal fun ThreatCard(threat: PopularThreatClassification) {
    val words = words()
    SectionCard(title = words.threatTitle, icon = Icons.Default.BugReport, help = Help.THREAT) {
        threat.suggestedThreatLabel?.let { KeyValueRow(words.threatLabel, it) }
        if (threat.popularThreatCategory.isNotEmpty()) {
            FieldLabel(words.threatKinds)
            NamedBy(threat.popularThreatCategory)
        }
        if (threat.popularThreatName.isNotEmpty()) {
            FieldLabel(words.threatNames)
            NamedBy(threat.popularThreatName)
        }
    }
}

/** Welche Namen am häufigsten fallen, im Vergleich zum häufigsten. */
@Composable
private fun NamedBy(names: List<ThreatCount>) {
    val most = names.maxOf { it.count }.coerceAtLeast(1)
    ShareBars(names.map {
        Share(it.value, pluralStringResource(R.plurals.report_engines, it.count, it.count), it.count / most.toFloat())
    })
}

/** Was geprüft wurde, in den Worten von jemandem, der es gerade geöffnet hätte. */
@Composable
internal fun SubjectCard(attr: ReportAttributes, label: String, app: InstalledApp?, domain: DomainInfo?) {
    val isLink = attr.url != null
    SectionCard(
        title = stringResource(R.string.report_subject),
        icon = if (isLink) Icons.Default.Link else Icons.Default.Description,
        help = if (isLink) Help.URL else Help.FILE_IDENTITY
    ) {
        if (isLink) {
            CopyableField(stringResource(R.string.report_address), attr.url.orEmpty())
            attr.finalUrl?.takeIf { it != attr.url }?.let { CopyableField(stringResource(R.string.report_leads_to), it) }
            attr.title?.takeIf { it.isNotBlank() }?.let { KeyValueRow(stringResource(R.string.report_page_title), it) }
            domain?.let { WebsiteRows(it) }
        } else {
            val name = app?.name ?: label.ifBlank { null } ?: attr.meaningfulName ?: attr.names.firstOrNull()
            name?.let { KeyValueRow(stringResource(R.string.report_name), it) }
            app?.versionName?.let { KeyValueRow(stringResource(R.string.report_version), it) }
            attr.typeDescription?.let { type ->
                val kind = attr.typeExtension?.takeIf { it.isNotBlank() }?.let { "$type (.$it)" } ?: type
                KeyValueRow(stringResource(R.string.report_kind), kind)
            }
            attr.size?.let { KeyValueRow(stringResource(R.string.report_size), formatFileSize(it)) }
        }
    }
}

/** Die Website hinter dem Link: wie alt sie ist und was die Engines von ihr halten. */
@Composable
private fun WebsiteRows(info: DomainInfo) {
    KeyValueRow(stringResource(R.string.report_website), info.domain)
    when (info) {
        is DomainInfo.Loading -> Quiet(stringResource(R.string.report_website_loading))
        is DomainInfo.Unavailable -> Quiet(
            stringResource(if (info.notFound) R.string.report_website_unknown else R.string.report_website_failed)
        )
        is DomainInfo.Ready -> {
            RegisteredRow(info.attributes)
            WebsiteVotesRow(info.attributes)
        }
    }
}

/** Das Alter sagt mehr als das Datum. Sehr neue Domains sind ein häufiges Zeichen für Betrug. */
@Composable
internal fun RegisteredRow(a: DomainAttributes) {
    val created = a.creationDate ?: return
    val days = domainAgeDays(created, System.currentTimeMillis() / 1000)
    val isNew = days != null && days < NEW_DOMAIN_DAYS
    val age = days?.let { stringResource(R.string.report_ago, spanText(it)) }
    KeyValueRow(
        stringResource(R.string.report_registered),
        listOfNotNull(age, formatDay(created)).joinToString(" · "),
        if (isNew) MaterialTheme.expressive.warning else MaterialTheme.colorScheme.onSurface
    )
}

@Composable
internal fun WebsiteVotesRow(a: DomainAttributes) {
    val e = MaterialTheme.expressive
    val tally = a.lastAnalysisStats.toTally()
    KeyValueRow(
        stringResource(R.string.report_website_votes),
        if (tally.total == 0) words().short(tally)
        else pluralStringResource(R.plurals.report_votes_of, tally.total, words().short(tally), tally.total),
        when {
            tally.vetoes > 0 -> e.danger
            tally.doubts > 0 -> e.warning
            else -> MaterialTheme.colorScheme.onSurface
        }
    )
}

/** „12 days“, „5 months“, „3 years“ */
@Composable
private fun spanText(days: Long): String = when {
    days < 60 -> pluralStringResource(R.plurals.report_span_days, days.toInt(), days.toInt())
    days < 730 -> (days / 30).toInt().let { pluralStringResource(R.plurals.report_span_months, it, it) }
    else -> (days / 365).toInt().let { pluralStringResource(R.plurals.report_span_years, it, it) }
}

@Composable
internal fun HistoryCard(attr: ReportAttributes, showCommunity: Boolean, detailed: Boolean) {
    val votes = attr.totalVotes?.takeIf { showCommunity && it.harmless + it.malicious > 0 }
    SectionCard(
        title = stringResource(R.string.report_history),
        icon = Icons.Default.CalendarMonth,
        help = Help.HISTORY
    ) {
        if (!detailed) {
            attr.firstSubmissionDate?.let { KeyValueRow(stringResource(R.string.report_first_seen), formatEpochSeconds(it)) }
            attr.lastAnalysisDate?.let { KeyValueRow(stringResource(R.string.report_last_checked), formatEpochSeconds(it)) }
            votes?.let {
                KeyValueRow(
                    stringResource(R.string.report_community_votes),
                    stringResource(R.string.report_community_votes_value, it.harmless, it.malicious)
                )
            }
            return@SectionCard
        }
        Timeline(
            stringResource(R.string.report_created) to attr.creationDate,
            stringResource(R.string.report_first_seen) to attr.firstSubmissionDate,
            stringResource(R.string.report_last_submitted) to attr.lastSubmissionDate,
            stringResource(R.string.report_last_checked) to attr.lastAnalysisDate
        )
        val numbers = listOf(
            stringResource(R.string.report_times_submitted) to attr.timesSubmitted,
            stringResource(R.string.report_sources) to attr.uniqueSources,
            stringResource(R.string.report_reputation) to attr.reputation
        ).mapNotNull { (label, n) -> n?.let { label to "$it" } }
        if (numbers.isNotEmpty()) NumberTiles(numbers)
        votes?.let { CommunityVotes(it) }
    }
}

/** Die Daten in ihrer echten Reihenfolge, mit der Zeit dazwischen. */
@Composable
private fun Timeline(vararg dates: Pair<String, Long?>) {
    val known = dates.mapNotNull { (title, at) -> at?.let { title to it } }.sortedBy { it.second }
    Route(known.mapIndexed { i, (title, at) ->
        val days = if (i == 0) 0 else (at - known[i - 1].second) / 86_400
        Stop(
            title, formatEpochSeconds(at),
            gap = if (days > 0) stringResource(R.string.report_later, spanText(days)) else null,
            gapHeight = if (days > 0) gapHeight(days) else 0.dp
        )
    })
}

@Composable
internal fun CommunityVotes(votes: Votes) {
    FieldLabel(stringResource(R.string.report_community_votes))
    Balance(
        votes.harmless, votes.malicious,
        stringResource(R.string.report_votes_harmless, votes.harmless),
        stringResource(R.string.report_votes_malicious, votes.malicious)
    )
}

/** Ab wann eine Domain als "neu" gilt. Phishing-Seiten sind meist nur Tage oder Wochen alt. */
internal const val NEW_DOMAIN_DAYS = 30

/** Alter in Tagen; null bei Daten in der Zukunft (fehlerhafte WHOIS-Angaben). */
internal fun domainAgeDays(createdEpochSec: Long, nowEpochSec: Long): Long? =
    (nowEpochSec - createdEpochSec).takeIf { it >= 0 }?.div(86_400)

// ---- Kommentare, auf Knopfdruck ----

@Composable
internal fun CommentsCard(info: CommentsInfo, onLoad: () -> Unit) {
    SectionCard(
        title = "Community comments",
        icon = Icons.AutoMirrored.Filled.Comment,
        help = Help.COMMENTS
    ) {
        when (info) {
            CommentsInfo.NotLoaded, CommentsInfo.Failed -> {
                if (info == CommentsInfo.Failed) {
                    Text(
                        "The comments couldn't be loaded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Text(
                    "Not part of the report: loading them uses one request from your daily quota.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onLoad) {
                    Text(if (info == CommentsInfo.Failed) "Try again" else "Load comments")
                }
            }

            CommentsInfo.Loading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                Text("Loading comments…", style = MaterialTheme.typography.bodyMedium)
            }

            is CommentsInfo.Ready -> {
                if (info.comments.isEmpty()) {
                    Text(
                        "Nobody has commented on this yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        "Written by VirusTotal users, not checked by anyone. Links in comments can't be opened from here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    info.comments.forEach { CommentItem(it) }
                }
            }
        }
    }
}

@Composable
private fun CommentItem(comment: CommentData) {
    val a = comment.attributes
    var expanded by remember(comment.id) { mutableStateOf(false) }
    // Nur Klartext: kein Linkify, kein HTML. Sehr lange Kommentare werden gekürzt.
    val text = remember(a.text) { a.text.trim().take(CommentsInfo.MAX_CHARS) }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                a.date?.let {
                    Text(
                        formatEpochSeconds(it),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                a.votes?.takeIf { it.positive + it.negative > 0 }?.let { v ->
                    Text(
                        "▲ ${v.positive}  ▼ ${v.negative}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (expanded) Int.MAX_VALUE else 6,
                overflow = TextOverflow.Ellipsis
            )
            if (a.tags.isNotEmpty()) TagFlow(tags = a.tags.take(8))
        }
    }
}
