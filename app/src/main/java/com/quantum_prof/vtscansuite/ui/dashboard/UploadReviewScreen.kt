// ui/dashboard/UploadReviewScreen.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.quantum_prof.vtscansuite.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.scan.ErrorText
import com.quantum_prof.vtscansuite.scan.SkipReason
import com.quantum_prof.vtscansuite.scan.UploadCandidate
import com.quantum_prof.vtscansuite.scan.UploadConsent
import com.quantum_prof.vtscansuite.scan.UploadItem
import com.quantum_prof.vtscansuite.scan.UploadItemStatus
import com.quantum_prof.vtscansuite.scan.UploadQueueState
import com.quantum_prof.vtscansuite.scan.UploadText
import com.quantum_prof.vtscansuite.scan.asTextSource
import androidx.compose.ui.platform.LocalContext
import com.quantum_prof.vtscansuite.ui.util.formatFileSize

/**
 * "Unbekannte Apps hochladen": erst Durchsicht und ausdrückliche Auswahl, dann Fortschritt.
 *
 * Nichts ist vorausgewählt. "Alle auswählen" ist eine eigene Handlung des Nutzers und wählt
 * höchstens [UploadConsent.MAX_ITEMS] Apps. Hochgeladen wird erst nach der Bestätigung im
 * Dialog, und nur, was zu diesem Zeitpunkt ausgewählt ist.
 */
@Composable
fun UploadReviewScreen(
    candidates: List<UploadCandidate>,
    state: UploadQueueState,
    hashCheckRunning: Boolean,
    onStart: (Set<String>) -> Unit,
    onCancel: () -> Unit,
    onResume: () -> Unit,
    onAcknowledge: () -> Unit
) {
    when (state) {
        is UploadQueueState.Running -> UploadProgressContent(
            items = state.items,
            summary = UploadText.progress(LocalContext.current.asTextSource(), state),
            fraction = state.fraction,
            headline = stringResource(R.string.upload_headline_running),
            canResume = false,
            retryHint = null,
            onCancel = onCancel,
            onResume = onResume,
            onDone = onAcknowledge
        )

        is UploadQueueState.Finished -> UploadProgressContent(
            items = state.items,
            summary = UploadText.summary(LocalContext.current.asTextSource(), state),
            fraction = state.fraction,
            headline = UploadText.title(LocalContext.current.asTextSource(), state.reason),
            canResume = state.canResume,
            retryHint = state.retryAfterSeconds?.let { pluralStringResource(R.plurals.upload_retry_hint, it.toInt(), it) },
            onCancel = onCancel,
            onResume = onResume,
            onDone = onAcknowledge,
            finished = true
        )

        UploadQueueState.Idle -> ReviewContent(candidates, hashCheckRunning, onStart)
    }
}

@Composable
private fun ReviewContent(
    candidates: List<UploadCandidate>,
    hashCheckRunning: Boolean,
    onStart: (Set<String>) -> Unit
) {
    // Nichts vorausgewählt. Wer vom Bildschirm weg und zurück geht, behält die Auswahl.
    var selected by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    val offered = candidates.map { it.packageName }.toSet()
    // Was nicht mehr angeboten wird (deinstalliert, inzwischen bekannt), fällt aus der Auswahl.
    val effective = selected.filter { it in offered }.toSet()
    val atLimit = effective.size >= UploadConsent.MAX_ITEMS

    Column(modifier = Modifier.fillMaxSize()) {
        Card(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.upload_warning_title), fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.upload_warning_body),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    stringResource(R.string.upload_submit_only),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.upload_selected_count, effective.size, candidates.size, UploadConsent.MAX_ITEMS),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                enabled = candidates.isNotEmpty(),
                onClick = {
                    selected = candidates.take(UploadConsent.MAX_ITEMS).map { it.packageName }.toSet()
                }
            ) { Text(stringResource(R.string.upload_select_all)) }
            TextButton(enabled = effective.isNotEmpty(), onClick = { selected = emptySet() }) {
                Text(stringResource(R.string.common_clear))
            }
        }

        if (candidates.isEmpty()) {
            Text(
                stringResource(R.string.upload_none_offered),
                modifier = Modifier.padding(24.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(candidates, key = { it.packageName }) { candidate ->
                val isSelected = candidate.packageName in effective
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = isSelected || !atLimit) {
                            selected = if (isSelected) effective - candidate.packageName
                            else effective + candidate.packageName
                        }
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isSelected,
                        enabled = isSelected || !atLimit,
                        onCheckedChange = {
                            selected = if (it) effective + candidate.packageName
                            else effective - candidate.packageName
                        }
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(candidate.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            (candidate.versionName ?: stringResource(R.string.upload_version_code, candidate.versionCode)) + " · " +
                                formatFileSize(candidate.apkSize),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Button(
            enabled = effective.isNotEmpty() && !hashCheckRunning,
            onClick = { confirming = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                if (hashCheckRunning) stringResource(R.string.upload_wait_for_check)
                else stringResource(R.string.upload_review_selected, effective.size)
            )
        }
    }

    if (confirming) {
        val chosen = candidates.filter { it.packageName in effective }
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(pluralStringResource(R.plurals.upload_confirm_title, chosen.size, chosen.size)) },
            text = {
                Text(
                    pluralStringResource(R.plurals.upload_confirm_body, chosen.size, formatFileSize(chosen.sumOf { it.apkSize }), chosen.size)
                )
            },
            confirmButton = {
                Button(onClick = {
                    confirming = false
                    onStart(chosen.map { it.packageName }.toSet())
                    selected = emptySet()
                }) { Text(stringResource(R.string.upload_action_upload)) }
            },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.common_cancel)) } }
        )
    }
}

@Composable
private fun UploadProgressContent(
    items: List<UploadItem>,
    summary: String,
    fraction: Float,
    headline: String,
    canResume: Boolean,
    retryHint: String?,
    onCancel: () -> Unit,
    onResume: () -> Unit,
    onDone: () -> Unit,
    finished: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(headline, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
        Text(summary, style = MaterialTheme.typography.bodyMedium)
        if (retryHint != null) Text(retryHint, style = MaterialTheme.typography.bodySmall)

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.consented.packageName }) { item ->
                Column {
                    Text(item.consented.name, fontWeight = FontWeight.SemiBold)
                    Text(
                        statusText(item),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!finished) {
                OutlinedButton(onClick = onCancel) { Text(stringResource(R.string.common_stop)) }
            } else {
                if (canResume) Button(onClick = onResume) { Text(stringResource(R.string.common_continue)) }
                OutlinedButton(onClick = onDone) { Text(stringResource(R.string.common_done)) }
            }
        }
    }
}

@Composable
private fun statusText(item: UploadItem): String = when (item.status) {
    UploadItemStatus.PENDING -> stringResource(R.string.upload_status_waiting)
    UploadItemStatus.UPLOADING -> stringResource(R.string.upload_status_uploading)
    UploadItemStatus.SUBMITTED -> stringResource(R.string.upload_status_submitted)
    UploadItemStatus.FAILED -> item.detail?.let { ErrorText.localize(LocalContext.current.asTextSource(), it) } ?: stringResource(R.string.upload_status_failed)
    UploadItemStatus.UNCERTAIN -> item.detail?.let { ErrorText.localize(LocalContext.current.asTextSource(), it) } ?: stringResource(R.string.upload_status_uncertain)
    UploadItemStatus.CANCELLED -> stringResource(R.string.upload_status_cancelled)
    UploadItemStatus.SKIPPED -> when (item.skipReason) {
        SkipReason.APP_GONE -> stringResource(R.string.upload_skip_gone)
        SkipReason.NOT_ELIGIBLE -> stringResource(R.string.upload_skip_not_eligible)
        SkipReason.CHANGED -> stringResource(R.string.upload_skip_changed)
        SkipReason.UNREADABLE -> stringResource(R.string.upload_skip_unreadable)
        SkipReason.HASH_CHANGED -> stringResource(R.string.upload_skip_hash_changed)
        null -> stringResource(R.string.upload_skip_generic)
    }
}
