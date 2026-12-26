// ui/components/AppActions.kt
package com.quantum_prof.vtscansuite.ui.components

import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.ui.theme.expressive
import com.quantum_prof.vtscansuite.ui.wording.words

/**
 * Was sich mit einer installierten App tun lässt, gegen die es Einwände gibt. Entfernt wird nur
 * über den Dialog von Android. Ohne Einwand und für Veto selbst steht hier nichts.
 */
@Composable
fun AppActions(app: InstalledApp, vetoes: Int, doubts: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    if (vetoes + doubts == 0 || app.packageName == context.packageName) return
    val view = LocalView.current
    val caution = words().uninstallCaution(vetoes)
    val wide = Modifier.fillMaxWidth()

    @Composable
    fun Info() = FilledTonalButton({
        triggerHaptic(view, HapticType.CLICK)
        context.openAppInfo(app.packageName)
    }, wide) { Text(stringResource(R.string.app_info)) }

    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        Text(
            if (app.isSystem) stringResource(R.string.app_system_note)
            else caution ?: stringResource(R.string.app_uninstall_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (app.isSystem) {
            Info()
            return@Column
        }
        val uninstall = {
            triggerHaptic(view, HapticType.CLICK)
            context.askToUninstall(app.packageName)
        }
        // Höchstens ein Veto kann ein Fehlalarm sein: dann erst nachsehen.
        if (caution != null) {
            Info()
            OutlinedButton(uninstall, wide) {
                Text(stringResource(R.string.app_uninstall), color = MaterialTheme.expressive.danger)
            }
        } else {
            FilledTonalButton(
                uninstall, wide,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.expressive.dangerContainer,
                    contentColor = MaterialTheme.expressive.onDangerContainer
                )
            ) { Text(stringResource(R.string.app_uninstall)) }
            OutlinedButton({
                triggerHaptic(view, HapticType.CLICK)
                context.openAppInfo(app.packageName)
            }, wide) { Text(stringResource(R.string.app_info)) }
        }
    }
}

/** Android fragt selbst nach. Veto erfährt nur, ob die App danach noch da ist. */
private fun Context.askToUninstall(packageName: String) =
    open(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null)))

private fun Context.openAppInfo(packageName: String) =
    open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))

private fun Context.open(intent: Intent) {
    runCatching { startActivity(intent) }
}
