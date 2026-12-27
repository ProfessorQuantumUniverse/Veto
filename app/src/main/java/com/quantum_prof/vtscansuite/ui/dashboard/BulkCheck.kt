// ui/dashboard/BulkCheck.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.scan.BulkCheckPlan
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.scan.StopReason
import com.quantum_prof.vtscansuite.ui.components.PrimaryButton
import com.quantum_prof.vtscansuite.ui.components.votering.Ballot
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.VoteRing
import com.quantum_prof.vtscansuite.ui.components.votering.VoteRingDefaults
import com.quantum_prof.vtscansuite.ui.theme.expressive
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
import com.quantum_prof.vtscansuite.ui.wording.words

/**
 * Der eine Einstieg in den Sammellauf, auf der Startseite und in der App-Liste derselbe:
 * ein Knopf mit der Zahl, die wirklich geprüft wird. Während des Laufs stehen dort der Stand
 * und der Abbruch.
 */
@Composable
internal fun BulkCheckControl(
    state: BulkCheckState,
    pendingApps: Int,
    requestsUsedToday: Int,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val planned = minOf(pendingApps, BulkCheckPlan.allowance(requestsUsedToday, LocalDailyLimit.current))
    when {
        state is BulkCheckState.Running -> BulkProgress(
            state = state,
            onCancel = {
                triggerHaptic(view, HapticType.CLICK)
                onCancel()
            },
            modifier = modifier
        )

        pendingApps == 0 -> Unit

        planned == 0 -> Text(
            stringResource(R.string.bulk_no_requests),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )

        else -> FilledTonalButton(
            onClick = {
                triggerHaptic(view, HapticType.CLICK)
                onStart()
            },
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            modifier = modifier
        ) {
            Icon(Icons.Default.TravelExplore, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(pluralStringResource(R.plurals.bulk_check, planned, planned))
        }
    }
}

/** Zeigt, was vom Tageskontingent verbraucht ist und wie viele Apps noch offen sind. */
@Composable
internal fun QuotaChip(used: Int, pendingApps: Int) {
    val remaining = ApiBudgetRepository.remaining(used, LocalDailyLimit.current)
    val low = remaining < LOW_BUDGET
    Surface(
        shape = RoundedCornerShape(50),
        color = if (low) MaterialTheme.expressive.warningContainer.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (low) MaterialTheme.expressive.warning.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.HourglassTop,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (low) MaterialTheme.expressive.warning
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                buildString {
                    append("$used / ${LocalDailyLimit.current} requests today")
                    if (pendingApps > 0) {
                        append(" · $pendingApps ")
                        append(if (pendingApps == 1) "app" else "apps")
                        append(" left")
                    }
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Letzte Rückfrage vor einem Sammellauf: was es kostet, wie lange es dauert – und der
 * wichtigste Satz, nämlich dass nichts hochgeladen wird.
 */
@Composable
internal fun BulkRunWarningDialog(
    pendingApps: Int,
    remainingRequests: Int,
    apiKeySaved: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val planned = minOf(pendingApps, ApiBudgetRepository.MAX_PER_RUN, remainingRequests)
    val estimateMinutes = (planned * ApiBudgetRepository.MIN_INTERVAL_MS / 60_000L).toInt()
    val view = LocalView.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.TravelExplore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                if (planned > 0) pluralStringResource(R.plurals.bulk_question, planned, planned)
                else stringResource(R.string.bulk_question_none)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Veto sends only the SHA-256 of each APK and asks whether VirusTotal " +
                        "already knows it. No file is uploaded, not even an unknown one.",
                    style = MaterialTheme.typography.bodyMedium
                )
                when {
                    !apiKeySaved -> Text(
                        "Add your VirusTotal API key in Settings first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )

                    pendingApps > 0 && planned <= 0 -> Text(
                        stringResource(R.string.bulk_no_requests),
                        style = MaterialTheme.typography.bodyMedium
                    )

                    planned <= 0 -> Text(
                        "Nothing to do: every app already has a current result.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    else -> {
                        Text(
                            buildString {
                                append("$planned ")
                                append(if (planned == 1) "app" else "apps")
                                append(", so $planned of your ${LocalDailyLimit.current} ")
                                append("daily requests. The free key allows ")
                                append("${ApiBudgetRepository.PER_MINUTE_LIMIT} per minute, so this takes ")
                                append(
                                    when {
                                        estimateMinutes < 1 -> "well under a minute."
                                        estimateMinutes == 1 -> "about a minute."
                                        else -> "about $estimateMinutes minutes."
                                    }
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "It keeps running in a notification if you leave the app, and you " +
                                "can stop it at any time. Everything found so far is kept.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (remainingRequests < LOW_BUDGET) {
                            Text(
                                "Only $remainingRequests requests are left today. The run stops " +
                                    "when they are used up and continues tomorrow.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.expressive.warning
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = apiKeySaved && planned > 0,
                onClick = {
                    triggerHaptic(view, HapticType.CLICK)
                    onConfirm()
                }
            ) { Text("Start") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        shape = MaterialTheme.shapes.extraLarge
    )
}

@Composable
internal fun BulkProgress(
    state: BulkCheckState.Running,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VoteRing(
                ballots = remember(state.done, state.total) { progressSeats(state.done, state.total) },
                diameter = 48.dp,
                // Neutral: Der Ring zeigt, wie viele an der Reihe waren, nicht was herauskam.
                colors = VoteRingDefaults.colors(clear = MaterialTheme.colorScheme.onSurfaceVariant),
                description = ""
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.bulk_progress, (state.done + 1).coerceAtMost(state.total), state.total),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    state.currentApp,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(onClick = onCancel) { Text(stringResource(R.string.bulk_stop)) }
        }
    }
}

/** Mehr Segmente wären in dieser Größe nicht zu unterscheiden. */
private const val PROGRESS_SEATS = 36

/** Der Stand des Sammellaufs: geprüfte Apps gefüllt, die übrigen noch offen. */
internal fun progressSeats(done: Int, total: Int): List<Ballot> {
    val seats = total.coerceIn(1, PROGRESS_SEATS)
    val filled = if (total <= 0) 0 else done.coerceIn(0, total) * seats / total
    return List(seats) { Ballot("", if (it < filled) Vote.CLEAR else Vote.OPEN) }
}

@Composable
internal fun BulkFinishedBanner(
    state: BulkCheckState.Finished,
    onContinue: (() -> Unit)?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val words = words()
    val headline = when (state.reason) {
        StopReason.COMPLETED -> "All apps checked"
        StopReason.RUN_LIMIT -> "Paused after ${state.checked} apps"
        StopReason.DAILY_LIMIT -> "Daily request limit reached"
        StopReason.RATE_LIMITED -> "VirusTotal asked us to slow down"
        StopReason.NO_CONNECTION -> stringResource(R.string.bulk_no_connection)
        StopReason.NO_API_KEY -> "No API key saved"
        StopReason.CANCELLED -> "Stopped"
    }
    val detail = when (state.reason) {
        StopReason.NO_API_KEY -> "Add your VirusTotal key in Settings first."
        StopReason.DAILY_LIMIT ->
            "Your key allows ${LocalDailyLimit.current} requests a day. " +
                "${state.remainingApps} apps are left for tomorrow."

        StopReason.NO_CONNECTION -> stringResource(R.string.bulk_no_connection_text, state.remainingApps)

        StopReason.RATE_LIMITED ->
            "Nothing was lost. ${state.remainingApps} apps are left, try again in a minute."

        else -> buildString {
            append("${state.checked} checked")
            if (state.unknown > 0) append(", ${state.unknown} unknown to VirusTotal")
            if (state.flagged > 0) append(", ${words.appsRaised(state.flagged)}")
            if (state.failed > 0) append(", ${state.failed} could not be read")
            if (state.remainingApps > 0) append(". ${state.remainingApps} left")
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        headline,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onDismiss) { Text("Got it") }
            }
            if (onContinue != null) {
                PrimaryButton(
                    text = "Continue with the rest",
                    icon = Icons.Default.PlayArrow,
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** Ab wann die Kontingent-Anzeige warnt. */
private const val LOW_BUDGET = 50
