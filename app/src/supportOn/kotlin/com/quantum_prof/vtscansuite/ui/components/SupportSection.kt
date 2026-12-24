package com.quantum_prof.vtscansuite.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.openUrl
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic

private const val KOFI_URL = "https://ko-fi.com/professorquantumuniverse"

// Ko-fi's own button colours, the same in light and dark theme.
private val KofiBlue = Color(0xFF72A4F2)
private val KofiInk = Color(0xFF202020)

/**
 * The Ko-fi card at the end of the settings.
 *
 * Only APK builds contain it. Bundles for Google Play compile the empty version in
 * `src/supportOff` instead, see `forPlay` in build.gradle.kts.
 */
@Composable
fun SupportSection() {
    val context = LocalContext.current
    val view = LocalView.current

    Spacer(Modifier.height(16.dp))
    Text(
        "Support Veto",
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleMedium,
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Veto is free, with no ads and no tracking. If it helps you, you can buy me a coffee.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = {
                    triggerHaptic(view, HapticType.CLICK)
                    openUrl(context, KOFI_URL)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(containerColor = KofiBlue, contentColor = KofiInk),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_kofi),
                    contentDescription = null,
                    modifier = Modifier.size(width = 35.dp, height = 28.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text("Support me on Ko-fi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
