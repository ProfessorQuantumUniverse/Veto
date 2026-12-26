// share/ShareSheet.kt
package com.quantum_prof.vtscansuite.share

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
import com.quantum_prof.vtscansuite.ui.wording.words
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** Vorschau und Wahl zwischen Bild und Text. Verlassen hat das Telefon bis dahin nichts. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSheet(report: FileReportResponse, label: String, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) { ShareSheetContent(report, label, onShared = onDismiss) }
}

@Composable
internal fun ShareSheetContent(report: FileReportResponse, label: String, onShared: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val words = words()
    val scope = rememberCoroutineScope()
    val target = remember(report, label) { shareTargetOf(report, label) }
    var namesTarget by rememberSaveable { mutableStateOf(false) }
    val card = remember(report, words, target, namesTarget) {
        shareCardOf(report, words, target.takeIf { namesTarget })
    }
    // Das gezeigte Bild ist genau das geteilte.
    val image by produceState<Pair<ShareCard, ImageBitmap>?>(null, card) {
        value = withContext(Dispatchers.Default) { card to renderShareCard(context, card) }
    }
    var isSharing by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.share_title), style = MaterialTheme.typography.titleLarge)
        Box(
            Modifier
                .widthIn(max = 300.dp)
                .fillMaxWidth()
                .aspectRatio(SHARE_WIDTH / SHARE_HEIGHT.toFloat())
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            image?.let { (shown, bitmap) ->
                Image(
                    bitmap,
                    contentDescription = listOfNotNull(
                        shown.verdict.title + ".", shown.verdict.headline, shown.verdict.detail, shown.target?.text
                    ).joinToString(" ").let { stringResource(R.string.share_preview, it) },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        if (target != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .toggleable(namesTarget, role = Role.Switch) {
                        triggerHaptic(view, HapticType.CLICK)
                        namesTarget = it
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(if (target.isLink) R.string.share_show_link else R.string.share_show_name),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        stringResource(if (target.isLink) R.string.share_show_link_text else R.string.share_show_name_text),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = namesTarget, onCheckedChange = null)
            }
        }
        // Erst wenn das Bild zum Schalter passt: Sonst ginge ein Name hinaus, der schon abgewählt ist.
        val ready = image?.takeIf { it.first == card }?.second
        Button(
            enabled = ready != null && !isSharing,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val picture = ready ?: return@Button
                triggerHaptic(view, HapticType.CLICK)
                isSharing = true
                scope.launch {
                    try {
                        val uri = withContext(Dispatchers.IO) { ShareImages.save(context, picture.asAndroidBitmap()) }
                        context.startActivity(imageIntent(context, uri))
                        onShared()
                    } catch (_: IOException) {
                        Toast.makeText(context, R.string.share_failed, Toast.LENGTH_LONG).show()
                    } finally {
                        isSharing = false
                    }
                }
            }
        ) { Text(stringResource(R.string.share_image)) }
        TextButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                triggerHaptic(view, HapticType.CLICK)
                context.startActivity(textIntent(context, shareText(report, words)))
                onShared()
            }
        ) { Text(stringResource(R.string.share_as_text)) }
    }
}
