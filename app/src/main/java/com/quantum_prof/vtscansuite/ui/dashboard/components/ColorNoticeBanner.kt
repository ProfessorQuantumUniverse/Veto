// ui/dashboard/components/ColorNoticeBanner.kt
package com.quantum_prof.vtscansuite.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R

/** Erscheint nach dem Update auf 4.0 genau einmal, bis eine der beiden Antworten gewählt ist. */
@Composable
fun ColorNoticeBanner(
    onUseWallpaperColors: () -> Unit,
    onKeep: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp)) {
            Text(stringResource(R.string.color_notice_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.color_notice_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onUseWallpaperColors) {
                    Text(stringResource(R.string.settings_wallpaper_colors))
                }
                TextButton(onClick = onKeep) { Text(stringResource(R.string.color_notice_keep)) }
            }
        }
    }
}
