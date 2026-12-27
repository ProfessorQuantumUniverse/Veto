// ui/dashboard/SavedScansScreen.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.data.model.SavedScan
import com.quantum_prof.vtscansuite.ui.components.fadesOutAtTop
import com.quantum_prof.vtscansuite.ui.components.votering.ListRing
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
import com.quantum_prof.vtscansuite.ui.components.votering.toTally
import com.quantum_prof.vtscansuite.ui.theme.Motion
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.formatEpochSeconds
import com.quantum_prof.vtscansuite.ui.util.pressScale
import com.quantum_prof.vtscansuite.ui.util.scaleOnPress
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
import com.quantum_prof.vtscansuite.ui.wording.words
import kotlinx.coroutines.launch

@Composable
fun SavedScansScreen(
    savedScans: List<SavedScan>,
    apiKeySaved: Boolean,
    onOpenSavedScan: (SavedScan) -> Unit,
    onDeleteSavedScan: (SavedScan) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Your saved scans",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black
        )
        Text(
            text = if (apiKeySaved) {
                "Reopen any scan to automatically refresh it with the latest VirusTotal results."
            } else {
                "Add an API key to refresh on reopen — saved results still open from cache."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (savedScans.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EmptyRing(120.dp)
                    Text(
                        words().savedEmpty,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Open a result and tap the bookmark icon to save it here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val list = rememberLazyListState()
            // Kommt der oberste Bericht zurück, soll er zu sehen sein und nicht über dem Rand liegen.
            // Noch vor dem Messen, sonst hält die Liste erst am bisherigen Eintrag fest.
            DisposableEffect(savedScans.first().id) {
                if (list.firstVisibleItemIndex == 0) list.requestScrollToItem(0, list.firstVisibleItemScrollOffset)
                onDispose {}
            }
            LazyColumn(
                state = list,
                modifier = Modifier.weight(1f).fadesOutAtTop(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
            ) {
                items(savedScans, key = { it.id }) { saved ->
                    SavedScanCard(
                        saved = saved,
                        modifier = Modifier.animateItem(),
                        onOpen = { onOpenSavedScan(saved) },
                        onDelete = { onDeleteSavedScan(saved) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedScanCard(
    saved: SavedScan,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val opening = remember { Animatable(0f) }
    var isLeaving by remember { mutableStateOf(false) }
    val attributes = saved.report.data.attributes
    val ballots = remember(saved.report) {
        ballotsOf(attributes.lastAnalysisResults.values, attributes.lastAnalysisStats)
    }
    val tally = attributes.lastAnalysisStats.toTally()
    val vote = when {
        tally.vetoes > 0 -> Vote.VETO
        tally.doubts > 0 -> Vote.DOUBT
        tally.total > 0 -> Vote.CLEAR
        else -> Vote.ABSTAINED
    }
    val colors = rowColors(vote)

    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    OutlinedCard(
        onClick = {
            triggerHaptic(view, HapticType.CLICK)
            if (!isLeaving) onOpen()
        },
        modifier = modifier
            .fillMaxWidth()
            .scaleOnPress(scale),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = colors.container, contentColor = colors.text),
        border = BorderStroke(1.dp, colors.border),
        interactionSource = interaction
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ListRing(ballots, saved.id, opening = { opening.value })
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    saved.label,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    words().short(tally),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.status
                )
                Text(
                    formatEpochSeconds(saved.savedAt / 1000),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.text.copy(alpha = 0.8f)
                )
            }
            IconButton(onClick = {
                if (isLeaving) return@IconButton
                isLeaving = true
                triggerHaptic(view, HapticType.CLICK)
                scope.launch {
                    // Wer den Bildschirm vorher verlässt, hat trotzdem gelöscht.
                    try {
                        opening.animateTo(1f, tween(Motion.DurationShort))
                    } finally {
                        onDelete()
                    }
                }
            }) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete saved scan",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
