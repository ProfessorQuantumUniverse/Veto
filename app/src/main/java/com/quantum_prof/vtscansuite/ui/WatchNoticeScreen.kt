// ui/WatchNoticeScreen.kt
package com.quantum_prof.vtscansuite.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R

/**
 * Was Veto auf einer Uhr zeigt, falls die Telefon-App dort installiert wurde (etwa per adb).
 *
 * Veto ist keine Uhren-App: API-Schlüssel, Dateiauswahl, Hashing großer APKs und lange Berichte
 * passen nicht auf ein Display von rund 200 dp. Statt einer abgeschnittenen Telefonoberfläche
 * steht hier ehrlich, wo Veto läuft. Auf einem runden Display hält der Rand von 15 % den Text
 * innerhalb des sichtbaren Kreises; zu langer Text scrollt.
 */
@Composable
fun WatchNoticeScreen() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val inset = maxWidth * ROUND_INSET
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = inset, vertical = inset / 2)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.PhoneAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    stringResource(R.string.watch_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    stringResource(R.string.watch_body),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Anteil der Breite, der auf runden Uhren seitlich frei bleibt (Ecken liegen außerhalb des Kreises). */
private const val ROUND_INSET = 0.15f
