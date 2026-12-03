// ui/results/ReanalysisSection.kt
package com.quantum_prof.vtscansuite.ui.results

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.scan.ErrorText
import com.quantum_prof.vtscansuite.scan.ReanalysisFailure
import com.quantum_prof.vtscansuite.scan.ReanalysisRunner
import com.quantum_prof.vtscansuite.scan.ReanalysisState
import com.quantum_prof.vtscansuite.scan.asTextSource
import com.quantum_prof.vtscansuite.ui.adaptive.focusRing

/** Was der Bericht zur erneuten Analyse braucht. Null: keine Unterstützung (etwa in Vorschauen). */
data class ReanalysisUi(
    val state: ReanalysisState?,
    val onRequest: () -> Unit,
    val onDismiss: () -> Unit
)

/** VirusTotal bietet die erneute Analyse für Dateien und URLs an, nicht für andere Objekttypen. */
fun supportsReanalysis(report: FileReportResponse): Boolean =
    report.data.id.isNotBlank() && report.data.type in setOf("file", "url")

private fun ReanalysisState?.isRunning() = this is ReanalysisState.Requesting || this is ReanalysisState.Accepted

/**
 * Knopf "Erneut analysieren", Rückfrage und Statuskarte. Die Karte trennt deutlich zwischen
 * "angefragt" und "fertig"; der Bericht darunter zeigt bis dahin das bisherige Ergebnis.
 */
@Composable
fun ReanalysisSection(report: FileReportResponse, ui: ReanalysisUi, modifier: Modifier = Modifier) {
    if (!supportsReanalysis(report)) return
    val isUrl = report.data.type == "url"
    val own = ui.state?.takeIf { it.itemId == report.data.id }
    val runningElsewhere = ui.state.isRunning() && own == null
    var confirm by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (own != null) StatusCard(own, onRetry = { confirm = true }, onDismiss = ui.onDismiss)

        val running = own.isRunning()
        OutlinedButton(
            onClick = { confirm = true },
            enabled = !running && !runningElsewhere,
            // Sichtbarer Fokus für die Fernbedienung, wie bei den übrigen Bedienelementen.
            modifier = Modifier.fillMaxWidth().focusRing()
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                text = when {
                    running -> stringResource(R.string.reanalysis_in_progress)
                    runningElsewhere -> stringResource(R.string.reanalysis_other_running)
                    else -> stringResource(R.string.reanalysis_action)
                },
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            icon = { Icon(Icons.Default.Refresh, contentDescription = null) },
            title = { Text(stringResource(R.string.reanalysis_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        if (isUrl) R.string.reanalysis_confirm_body_url else R.string.reanalysis_confirm_body_file,
                        ReanalysisRunner.MAX_REQUESTS
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    confirm = false
                    ui.onRequest()
                }) { Text(stringResource(R.string.reanalysis_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }
}

@Composable
private fun StatusCard(state: ReanalysisState, onRetry: () -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val (container, icon) = when (state) {
        is ReanalysisState.Failed -> colors.errorContainer to Icons.Default.ErrorOutline
        is ReanalysisState.Completed -> colors.primaryContainer to Icons.Default.CheckCircle
        else -> colors.secondaryContainer to Icons.Default.Info
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = container),
        modifier = Modifier
            .fillMaxWidth()
            // Statuswechsel werden von TalkBack angesagt.
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.isRunning()) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    StatusIcon(icon)
                }
                Text(
                    title(state),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
            Text(body(state), style = MaterialTheme.typography.bodyMedium)
            if (!state.isRunning()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state is ReanalysisState.Failed && state.mayRetry()) {
                        TextButton(onClick = onRetry) { Text(stringResource(R.string.reanalysis_retry)) }
                    }
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_got_it)) }
                }
            }
        }
    }
}

@Composable
private fun StatusIcon(icon: ImageVector) = Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))

/** Erneut versuchen hilft nicht, wenn das Element fehlt, nicht unterstützt wird oder der Schlüssel fehlt. */
private fun ReanalysisState.Failed.mayRetry() =
    failure !in setOf(ReanalysisFailure.NO_KEY, ReanalysisFailure.NOT_FOUND, ReanalysisFailure.UNSUPPORTED)

@Composable
private fun title(state: ReanalysisState): String = stringResource(
    when (state) {
        is ReanalysisState.Requesting -> R.string.reanalysis_requesting_title
        is ReanalysisState.Accepted -> R.string.reanalysis_waiting_title
        is ReanalysisState.Completed -> R.string.reanalysis_done_title
        is ReanalysisState.StillRunning -> R.string.reanalysis_still_running_title
        is ReanalysisState.Failed ->
            if (state.accepted) R.string.reanalysis_check_failed_title else R.string.reanalysis_failed_title
    }
)

@Composable
private fun body(state: ReanalysisState): String = when (state) {
    is ReanalysisState.Requesting -> stringResource(R.string.reanalysis_requesting_body)
    is ReanalysisState.Accepted -> stringResource(R.string.reanalysis_waiting_body)
    is ReanalysisState.Completed -> stringResource(R.string.reanalysis_done_body)
    is ReanalysisState.StillRunning ->
        pluralStringResource(R.plurals.reanalysis_still_running_body, state.waitedMinutes, state.waitedMinutes)
    is ReanalysisState.Failed -> {
        val reason = failureText(state)
        if (state.accepted) stringResource(R.string.reanalysis_after_accept, reason) else reason
    }
}

@Composable
private fun failureText(state: ReanalysisState.Failed): String {
    val text = LocalContext.current.asTextSource()
    val code = state.code ?: 0
    return when (state.failure) {
        ReanalysisFailure.NO_KEY -> stringResource(R.string.reanalysis_err_no_key)
        ReanalysisFailure.BUSY -> ErrorText.localize(text, state.detail)
        ReanalysisFailure.BUDGET -> stringResource(R.string.reanalysis_err_budget)
        ReanalysisFailure.RATE_LIMITED -> state.retryAfterSeconds
            ?.let { pluralStringResource(R.plurals.reanalysis_err_rate_wait, it.toInt(), it) }
            ?: stringResource(R.string.reanalysis_err_rate)
        ReanalysisFailure.AUTH -> stringResource(R.string.reanalysis_err_auth, code)
        ReanalysisFailure.NOT_FOUND -> stringResource(R.string.reanalysis_err_not_found)
        ReanalysisFailure.UNSUPPORTED -> stringResource(R.string.reanalysis_err_unsupported, code)
        ReanalysisFailure.SERVER -> stringResource(R.string.reanalysis_err_server, code)
        ReanalysisFailure.NETWORK ->
            state.detail?.let { ErrorText.localize(text, it) } ?: stringResource(R.string.err_net_connect)
        ReanalysisFailure.UNKNOWN ->
            state.detail?.let { ErrorText.localize(text, it) } ?: stringResource(R.string.err_unexpected)
    }
}
