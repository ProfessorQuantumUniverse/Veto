// ui/dashboard/ScanWindow.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.scan.CancelStage
import com.quantum_prof.vtscansuite.ui.components.votering.ConsultRing
import com.quantum_prof.vtscansuite.ui.components.votering.LocalRingTravel
import com.quantum_prof.vtscansuite.ui.components.votering.RingAnswer
import com.quantum_prof.vtscansuite.ui.components.votering.RingScene
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.formatFileSize
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
import com.quantum_prof.vtscansuite.ui.wording.words
import kotlinx.coroutines.delay
import java.util.Locale

/** Ob dieser Zustand ins Scan-Fenster gehört. */
val DashboardState.isConsulting: Boolean
    get() = this is DashboardState.Loading || this is DashboardState.UploadConsent ||
        this is DashboardState.Error || this is DashboardState.Cancelled

/**
 * Die Beratung: alles zwischen „Scan“ und dem Urteil. Jeder Zustand sagt, was gerade wirklich
 * passiert; Stimmen gibt es hier noch keine.
 *
 * @param state der letzte Zustand der Beratung.
 * @param isOver das Ergebnis ist da oder das Fenster geht zu: Der Ring kommt zur Ruhe.
 */
@Composable
fun ScanWindow(
    state: DashboardState,
    isOver: Boolean,
    onRunInBackground: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    onConfirmUpload: () -> Unit,
    onDeclineUpload: () -> Unit,
    /** Nur für Tests: sonst die laufende Uhr. */
    fixedNow: Long? = null
) {
    val now = fixedNow ?: rememberNow(ticking = !isOver)
    val limit = (state as? DashboardState.Error)?.limit
    val wait = limit?.retryAt?.let { ((it - now + 999) / 1000).toInt().coerceAtLeast(0) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        BoxWithConstraints(Modifier.safeDrawingPadding()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Oben verankert: Wechselt der Text darunter, bleibt der Ring an seinem Platz.
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = state.scanLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                    textAlign = TextAlign.Center
                )
                Column(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .padding(top = this@BoxWithConstraints.maxHeight * 0.12f, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScanRing(state, isOver, now, wait)
                    ScanText(state, now, wait)
                }
                }
                ScanButtons(
                    state = state,
                    canRetry = limit == null || (!limit.isDaily && (wait == null || wait == 0)),
                    onRunInBackground = onRunInBackground,
                    onCancel = onCancel,
                    onRetry = onRetry,
                    onClose = onClose,
                    onConfirmUpload = onConfirmUpload,
                    onDeclineUpload = onDeclineUpload
                )
            }
        }
    }
}

private val DashboardState.scanLabel: String
    get() = when (this) {
        is DashboardState.Loading -> label
        is DashboardState.UploadConsent -> label
        is DashboardState.Error -> label
        is DashboardState.Cancelled -> label
        else -> ""
    }

@Composable
private fun rememberNow(ticking: Boolean): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(ticking) {
        while (ticking) {
            now = System.currentTimeMillis()
            delay(250)
        }
    }
    return now
}

private fun sceneOf(state: DashboardState): RingScene = when (state) {
    is DashboardState.Loading -> when (state.phase) {
        ScanPhase.CHECKING, ScanPhase.SUBMITTING -> RingScene.LOOKUP
        ScanPhase.UPLOADING -> RingScene.UPLOAD
        ScanPhase.ANALYZING -> RingScene.WAIT
        ScanPhase.FETCHING -> RingScene.STILL
    }
    is DashboardState.UploadConsent -> RingScene.QUESTION
    is DashboardState.Error -> if (state.limit?.isDaily == false) RingScene.RECESS else RingScene.STILL
    else -> RingScene.STILL
}

@Composable
private fun ScanRing(state: DashboardState, isOver: Boolean, now: Long, wait: Int?) {
    val words = words()
    val scene = if (isOver) RingScene.STILL else sceneOf(state)
    val loading = state as? DashboardState.Loading
    // Platz für das Blatt, das vor der Öffnung wartet. Immer da, damit darunter nichts rückt.
    Box(Modifier.padding(bottom = 44.dp), contentAlignment = Alignment.Center) {
        ConsultRing(
            scene = scene,
            modifier = LocalRingTravel.current?.fromScan() ?: Modifier,
            progress = loading?.progress ?: 0f,
            waited = if (wait == null) 0f else 1f - wait / 60f
        ) {
            val answer = when {
                isOver -> null
                scene == RingScene.UPLOAD ->
                    stringResource(R.string.scan_uploaded, ((loading?.progress ?: 0f) * 100).toInt())
                scene == RingScene.WAIT -> stringResource(R.string.scan_waited, clock(now - (loading?.startedAt ?: now)))
                scene == RingScene.RECESS -> words.limitAnswer
                state is DashboardState.Error && state.limit != null -> words.limitDayAnswer
                state is DashboardState.Error -> stringResource(R.string.scan_failed_answer)
                state is DashboardState.Cancelled -> stringResource(R.string.scan_stopped_answer)
                else -> null
            }
            // Zahlen zählen einfach weiter; geblendet wird nur, wenn etwas anderes dort steht.
            AnimatedContent(
                targetState = answer?.let { (scene to state::class) to it },
                contentKey = { it?.first },
                transitionSpec = {
                    // Beim Hochladen gehört die Mitte erst dem Blatt, dann den Prozenten.
                    val wait = if (scene == RingScene.UPLOAD) 380 else 150
                    fadeIn(tween(200, wait)) togetherWith fadeOut(tween(120)) using SizeTransform(clip = false)
                },
                contentAlignment = Alignment.Center,
                label = "scanAnswer"
            ) { shown ->
                if (shown != null) RingAnswer(shown.second, MaterialTheme.colorScheme.onSurface)
            }
        }
        WaitingSheet(scene)
    }
}

/**
 * Die Datei bei der Upload-Frage: Sie wartet vor der Öffnung. Mit der Zustimmung gleitet sie
 * hinein, bei „Nein“ zurück.
 */
@Composable
private fun WaitingSheet(scene: RingScene) {
    val asks = scene == RingScene.QUESTION
    val place by animateFloatAsState(
        when (scene) {
            RingScene.QUESTION -> 116f
            RingScene.UPLOAD -> 0f
            else -> 160f
        },
        tween(400), label = "sheet"
    )
    val shown by animateFloatAsState(
        if (asks) 1f else 0f,
        if (scene == RingScene.UPLOAD) tween(130, 270) else tween(250),
        label = "sheetAlpha"
    )
    val color = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .graphicsLayer {
                translationY = place.dp.toPx()
                alpha = shown
            }
            .size(44.dp)
            .drawBehind { drawSheet(color) }
    )
}

@Composable
private fun ScanText(state: DashboardState, now: Long, wait: Int?) {
    val words = words()
    var speaks = true
    val headline: String
    val lines: List<String>
    when (state) {
        is DashboardState.Loading -> {
            headline = words.phase(state.phase)
            lines = when (state.phase) {
                ScanPhase.UPLOADING -> listOf(stringResource(R.string.scan_leave))
                ScanPhase.ANALYZING -> listOf(
                    words.analyzingText,
                    stringResource(
                        if (now - state.startedAt < 120_000) R.string.scan_estimate else R.string.scan_estimate_long
                    ) + " " + stringResource(R.string.scan_leave)
                )
                else -> emptyList()
            }
        }
        is DashboardState.UploadConsent -> {
            headline = words.uploadTitle
            lines = listOfNotNull(
                stringResource(R.string.scan_upload_untouched),
                stringResource(
                    R.string.scan_upload_details,
                    state.label.ifBlank { stringResource(R.string.scan_upload_this_file) },
                    formatFileSize(state.sizeBytes)
                ),
                if (state.isInstalledApp) stringResource(R.string.scan_upload_owner) else null,
                stringResource(R.string.scan_upload_warning)
            )
        }
        is DashboardState.Error -> when {
            state.limit == null -> {
                headline = state.errorMsg
                lines = emptyList()
            }
            state.limit.isDaily -> {
                headline = words.limitDay
                lines = listOf(stringResource(R.string.limit_day_text))
            }
            else -> {
                // Jede Sekunde vorgelesen wäre unerträglich.
                speaks = wait == null || wait == 0
                headline = when (wait) {
                    null -> stringResource(R.string.limit_unknown)
                    0 -> stringResource(R.string.limit_over)
                    else -> pluralStringResource(R.plurals.limit_seconds, wait, wait)
                }
                lines = listOf(stringResource(R.string.limit_rule))
            }
        }
        is DashboardState.Cancelled -> {
            headline = stringResource(
                when (state.stage) {
                    CancelStage.BEFORE_UPLOAD -> R.string.scan_stopped_before
                    CancelStage.BEFORE_SUBMIT -> R.string.scan_stopped_link
                    CancelStage.WHILE_SENDING -> R.string.scan_stopped_sending
                    CancelStage.AFTER_UPLOAD -> R.string.scan_stopped_after
                }
            )
            lines = emptyList()
        }
        else -> return
    }
    Text(
        headline,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
        modifier = if (speaks) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier
    )
    lines.forEach {
        Text(
            it,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ScanButtons(
    state: DashboardState,
    canRetry: Boolean,
    onRunInBackground: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    onConfirmUpload: () -> Unit,
    onDeclineUpload: () -> Unit
) {
    val view = LocalView.current
    fun tapped(action: () -> Unit): () -> Unit = {
        triggerHaptic(view, HapticType.CLICK)
        action()
    }
    val wide = Modifier.fillMaxWidth()
    Column(
        modifier = Modifier.widthIn(max = 420.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        when (state) {
            is DashboardState.UploadConsent -> {
                Button(tapped(onConfirmUpload), wide) { Text(stringResource(R.string.scan_upload_confirm)) }
                TextButton(tapped(onDeclineUpload), wide) { Text(stringResource(R.string.scan_upload_decline)) }
            }
            is DashboardState.Error -> {
                if (state.limit?.isDaily != true) {
                    Button(tapped(onRetry), wide, enabled = canRetry) { Text(stringResource(R.string.scan_retry)) }
                }
                TextButton(tapped(onClose), wide) { Text(stringResource(R.string.scan_close)) }
            }
            is DashboardState.Cancelled ->
                FilledTonalButton(tapped(onClose), wide) { Text(stringResource(R.string.scan_close)) }
            else -> {
                FilledTonalButton(tapped(onRunInBackground), wide) { Text(stringResource(R.string.scan_background)) }
                TextButton(tapped(onCancel), wide) { Text(stringResource(R.string.scan_cancel)) }
            }
        }
    }
}

/** „1:24“ */
private fun clock(millis: Long): String {
    val seconds = (millis / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)
}
