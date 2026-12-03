// ui/dashboard/components/SharedUrlConfirmDialog.kt
package com.quantum_prof.vtscansuite.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R

/**
 * Fragt, bevor eine mit Veto geteilte Adresse an VirusTotal geht. Die Adresse wird vollständig
 * gezeigt, damit der Nutzer sieht, was gesendet würde. Abbrechen, Zurück oder Tippen daneben
 * senden nichts.
 */
@Composable
fun SharedUrlConfirmDialog(
    url: String,
    apiKeySaved: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Link, contentDescription = null) },
        title = { Text(stringResource(R.string.share_confirm_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    url,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace
                )
                Text(stringResource(R.string.share_confirm_body))
                if (!apiKeySaved) {
                    Text(
                        stringResource(R.string.share_confirm_no_key),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, enabled = apiKeySaved) {
                Text(stringResource(R.string.share_confirm_check))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}
