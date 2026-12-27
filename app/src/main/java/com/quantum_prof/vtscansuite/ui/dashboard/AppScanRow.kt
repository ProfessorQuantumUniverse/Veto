// ui/dashboard/AppScanRow.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.model.AppScanOutcome
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.ui.components.votering.ListRing
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
import com.quantum_prof.vtscansuite.ui.theme.expressive
import com.quantum_prof.vtscansuite.ui.util.pressScale
import com.quantum_prof.vtscansuite.ui.util.scaleOnPress
import com.quantum_prof.vtscansuite.ui.wording.words

/** Wie eine Zeile zeigt, was über die App oder den Bericht bekannt ist. */
internal data class RowColors(val container: Color, val border: Color, val status: Color, val text: Color)

/**
 * Jedes Ergebnis hat seine eigene Fläche: Vetos rot, Verdacht orange, ohne Veto ein Hauch Grün.
 * Unbekannt ist neutral gefüllt, noch nicht geprüft nur umrandet.
 */
@Composable
internal fun rowColors(vote: Vote): RowColors {
    val e = MaterialTheme.expressive
    val scheme = MaterialTheme.colorScheme
    return when (vote) {
        Vote.VETO -> RowColors(e.dangerContainer, e.danger.copy(alpha = 0.55f), e.danger, e.onDangerContainer)
        Vote.DOUBT -> RowColors(e.warningContainer, e.warning.copy(alpha = 0.55f), e.warning, e.onWarningContainer)
        Vote.CLEAR, Vote.UNDETECTED -> RowColors(
            lerp(scheme.surfaceContainerHigh, e.safeContainer, 0.3f), e.safe.copy(alpha = 0.3f), e.safe, scheme.onSurface
        )
        Vote.ABSTAINED -> RowColors(
            scheme.surfaceContainerHighest, scheme.outlineVariant, scheme.onSurfaceVariant, scheme.onSurface
        )
        Vote.OPEN -> RowColors(Color.Transparent, scheme.outlineVariant, scheme.onSurfaceVariant, scheme.onSurface)
    }
}

/** Das Ergebnis einer App in Worten. */
@Composable
internal fun AppStatusText(record: AppScanRecord?, isSystem: Boolean) {
    Text(
        when {
            record == null && isSystem -> stringResource(R.string.status_system_app)
            record == null -> stringResource(R.string.status_not_checked)
            record.outcome == AppScanOutcome.UNKNOWN -> stringResource(R.string.status_not_on_virustotal)
            else -> words().short(record.malicious, record.suspicious, record.total)
        },
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = rowColors(voteOf(record)).status
    )
}

/** Platzhalter, solange die App-Liste aufgebaut wird. */
@Composable
internal fun AppRowSkeleton() {
    val shade = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(shade, CircleShape)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(14.dp)
                        .background(shade, RoundedCornerShape(50))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.3f)
                        .height(10.dp)
                        .background(shade, RoundedCornerShape(50))
                )
            }
        }
    }
}

@Composable
internal fun AppScanRow(
    app: InstalledApp,
    record: AppScanRecord?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onOpen: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)

    // Icon erst laden, wenn die Zeile wirklich gebaut wird.
    var icon by remember(app.packageName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(app.packageName) { icon = loadIcon(app.packageName) }

    val colors = rowColors(voteOf(record))
    OutlinedCard(
        onClick = onOpen,
        modifier = Modifier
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
            val bitmap = icon
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp)
                )
            } else {
                Icon(
                    Icons.Default.Android,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    app.name,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AppStatusText(record, app.isSystem)
                val quiet = if (record?.flagged == 0 || record == null) MaterialTheme.colorScheme.onSurfaceVariant
                else colors.text.copy(alpha = 0.8f)
                // Zuerst, wann geprüft wurde: Lang werden nur Version und Paketname.
                val facts = listOfNotNull(
                    record?.let { stringResource(R.string.app_checked, relativeTime(it.checkedAt)) },
                    app.versionName?.let { stringResource(R.string.app_version, it) }
                )
                if (facts.isNotEmpty()) {
                    Text(
                        facts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = quiet,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = quiet,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis
                )
            }

            val ballots = remember(record) { ballotsOf(record) }
            ListRing(ballots, record?.sha256)
        }
    }
}

/** "vor 5 Minuten" ohne Bibliothek – grob reicht hier völlig. */
internal fun relativeTime(epochMillis: Long): String {
    val minutes = ((System.currentTimeMillis() - epochMillis) / 60_000L).coerceAtLeast(0)
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 60 * 24 -> "${minutes / 60} h ago"
        else -> "${minutes / (60 * 24)} d ago"
    }
}
