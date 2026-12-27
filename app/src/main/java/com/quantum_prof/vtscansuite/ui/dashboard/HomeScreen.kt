// ui/dashboard/HomeScreen.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.security.BuildIntegrity
import com.quantum_prof.vtscansuite.ui.components.votering.Ballot
import com.quantum_prof.vtscansuite.ui.components.votering.OPEN_SEATS
import com.quantum_prof.vtscansuite.ui.components.votering.RingAnswer
import com.quantum_prof.vtscansuite.ui.components.votering.RingAtRest
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.VoteRing
import com.quantum_prof.vtscansuite.ui.dashboard.components.ClipboardBanner
import com.quantum_prof.vtscansuite.ui.dashboard.components.ColorNoticeBanner
import com.quantum_prof.vtscansuite.ui.dashboard.components.UnofficialBuildBanner
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
import com.quantum_prof.vtscansuite.ui.wording.words

@Composable
@Suppress("ModifierParameter") // gilt dem Ring, nicht dem ganzen Bildschirm
fun HomeScreen(
    apiKeySaved: Boolean,
    /** Null, solange die App-Liste noch gelesen wird. */
    appRing: AppRingState?,
    clipboardUrl: String?,
    savedCount: Int,
    onScanClipboard: (String) -> Unit,
    onNavigateTo: (DashboardSubScreen) -> Unit,
    onOpenApps: (AppFilter) -> Unit,
    bulkCheck: BulkCheckState = BulkCheckState.Idle,
    /** Öffnet den Warndialog für einen Sammellauf. */
    onRequestBulkRun: () -> Unit = {},
    onCancelBulkCheck: () -> Unit = {},
    /** Heute verbrauchte VirusTotal-Anfragen, lokal mitgezählt. */
    requestsUsedToday: Int = 0,
    dailyLimit: Int = ApiBudgetRepository.DAILY_LIMIT,
    ringTime: () -> Float = RingAtRest,
    /** Verbindet den Ring mit dem kleinen in der App-Liste. */
    ringModifier: Modifier = Modifier,
    ringAnswerModifier: Modifier = Modifier,
    unofficialBuild: BuildIntegrity.Result? = null,
    onDismissUnofficialBuild: () -> Unit = {},
    showColorNotice: Boolean = false,
    onUseWallpaperColors: () -> Unit = {},
    onDismissColorNotice: () -> Unit = {}
) {
    val view = LocalView.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        unofficialBuild?.let {
            UnofficialBuildBanner(result = it, onDismiss = onDismissUnofficialBuild)
        }

        // Vor Android 12 gibt es keine Hintergrundbild-Farben, dort hat sich nichts geändert.
        if (showColorNotice && supportsWallpaperColors) {
            ColorNoticeBanner(onUseWallpaperColors = onUseWallpaperColors, onKeep = onDismissColorNotice)
        }

        if (apiKeySaved) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AppRingPanel(appRing, ringTime, ringModifier, ringAnswerModifier, requestsUsedToday, dailyLimit) {
                    triggerHaptic(view, HapticType.CLICK)
                    onOpenApps(
                        when {
                            appRing == null -> AppFilter.ALL
                            appRing.vetoes > 0 -> AppFilter.VETOES
                            appRing.doubts > 0 -> AppFilter.DOUBTS
                            else -> AppFilter.ALL
                        }
                    )
                }
                BulkCheckControl(
                    state = bulkCheck,
                    pendingApps = appRing?.pending ?: 0,
                    requestsUsedToday = requestsUsedToday,
                    onStart = onRequestBulkRun,
                    onCancel = onCancelBulkCheck
                )
            }
        } else {
            MissingKeyPanel {
                triggerHaptic(view, HapticType.CLICK)
                onNavigateTo(DashboardSubScreen.Settings)
            }
        }

        ClipboardBanner(
            visible = !clipboardUrl.isNullOrBlank() && apiKeySaved,
            url = clipboardUrl ?: "",
            onScanClick = {
                triggerHaptic(view, HapticType.CLICK)
                onScanClipboard(clipboardUrl ?: "")
            }
        )

        val tiles = listOf<@Composable (Modifier) -> Unit>(
            {
                HomeTile(ScanGlyph.Link, stringResource(R.string.home_scan_link), stringResource(R.string.home_scan_link_text), it) {
                    onNavigateTo(DashboardSubScreen.UrlScan)
                }
            },
            {
                HomeTile(ScanGlyph.File, stringResource(R.string.home_scan_file), stringResource(R.string.home_scan_file_text), it) {
                    onNavigateTo(DashboardSubScreen.CustomFileScan)
                }
            },
            { HomeTile(ScanGlyph.Apps, stringResource(R.string.home_scan_apps), stringResource(R.string.home_scan_apps_text), it) { onOpenApps(AppFilter.ALL) } },
            {
                val text = if (savedCount > 0) pluralStringResource(R.plurals.home_saved_count, savedCount, savedCount)
                else stringResource(R.string.home_saved_text)
                HomeTile(ScanGlyph.Saved, stringResource(R.string.home_saved), text, it) {
                    onNavigateTo(DashboardSubScreen.SavedScans)
                }
            }
        )
        // Zu zweit nebeneinander, damit alles auf einen Blick passt. Große Schrift bekommt die volle Breite.
        val columns = if (LocalDensity.current.fontScale > 1.3f) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            tiles.chunked(columns).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) {
                    row.forEach { tile -> tile(Modifier.weight(1f).fillMaxHeight()) }
                }
            }
        }
    }
}

@Composable
@Suppress("ModifierParameter") // gilt dem Ring, nicht dem ganzen Bildschirm
private fun AppRingPanel(
    ring: AppRingState?,
    time: () -> Float,
    ringModifier: Modifier,
    answerModifier: Modifier,
    requestsUsedToday: Int,
    dailyLimit: Int,
    onOpen: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(onClickLabel = stringResource(R.string.app_ring_open), onClick = onOpen)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val secondary = MaterialTheme.colorScheme.onSurfaceVariant
        Box(contentAlignment = Alignment.Center) {
            AppRing(ring, ringModifier, diameter = 248.dp, time = time)
            if (ring != null && ring.apps > 0) {
                RingAnswer(
                    if (ring.checked > 0) stringResource(R.string.app_ring_checked, ring.checked)
                    else pluralStringResource(R.plurals.app_ring_apps, ring.apps, ring.apps),
                    MaterialTheme.colorScheme.onSurface,
                    answerModifier
                )
            }
        }
        Text(
            ring?.summary() ?: stringResource(R.string.app_ring_reading),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (ring != null && ring.apps > 0) {
            Text(
                if (ring.isGrouped) stringResource(R.string.app_ring_legend_grouped, ring.apps)
                else pluralStringResource(R.plurals.app_ring_legend, ring.apps, ring.apps),
                style = MaterialTheme.typography.bodyMedium,
                color = secondary,
                textAlign = TextAlign.Center
            )
        }
        Text(
            stringResource(R.string.home_requests_today, requestsUsedToday, dailyLimit),
            style = MaterialTheme.typography.bodySmall,
            color = secondary,
            textAlign = TextAlign.Center
        )
    }
}

/** „3 unknown · 1 with vetoes“ */
@Composable
internal fun AppRingState.summary(): String {
    if (apps == 0) return stringResource(R.string.app_ring_empty)
    if (checked == 0) return stringResource(R.string.app_ring_unchecked)
    val words = words()
    val parts = buildList {
        if (unknown > 0) add(stringResource(R.string.app_ring_unknown, unknown))
        if (doubts > 0) add(words.appsSuspicious(doubts))
        if (vetoes > 0) add(words.appsFlagged(vetoes))
    }
    return if (parts.isEmpty()) words.appsClear else parts.joinToString(" · ")
}

/** Der App-Ring ohne Mitte, für Startseite und App-Liste derselbe. */
@Composable
internal fun AppRing(
    ring: AppRingState?,
    modifier: Modifier = Modifier,
    diameter: Dp,
    time: () -> Float = RingAtRest
) = VoteRing(
    ballots = ring?.ballots?.ifEmpty { null } ?: EmptySeats,
    modifier = modifier,
    diameter = diameter,
    time = time,
    description = if (ring == null) stringResource(R.string.app_ring_reading)
    else stringResource(R.string.app_ring_a11y, ring.checked, ring.apps)
)

private val EmptySeats = List(OPEN_SEATS) { Ballot("", Vote.OPEN) }

/** Ohne Schlüssel kann niemand abstimmen: Der Ring bleibt offen. */
@Composable
private fun MissingKeyPanel(onAddKey: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        VoteRing(
            ballots = remember { List(60) { Ballot("", Vote.ABSTAINED) } },
            diameter = 248.dp,
            sweepDegrees = 300f,
            description = ""
        ) {
            Icon(
                Icons.Default.Key,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
        }
        Text(stringResource(R.string.app_ring_no_key), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.app_ring_no_key_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        FilledTonalButton(onClick = onAddKey, modifier = Modifier.padding(top = 8.dp)) {
            Text(stringResource(R.string.app_ring_add_key))
        }
    }
}

@Composable
private fun HomeTile(
    glyph: ScanGlyph,
    title: String,
    text: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "glyph"
    )
    Card(
        onClick = {
            triggerHaptic(view, HapticType.CLICK)
            onClick()
        },
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        interactionSource = interaction
    ) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(2.dp)) {
            ScanGlyphMark(glyph, Modifier.padding(bottom = 10.dp), press = { press.value })
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
