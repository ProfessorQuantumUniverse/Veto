// ui/components/TopFade.kt
package com.quantum_prof.vtscansuite.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** So weit blendet der Inhalt unter der Kopfleiste aus. In Ruhe beginnt er erst darunter. */
val TopFadeHeight = 16.dp

/**
 * Die Kopfleiste hat nie eine eigene Fläche. Was unter ihr verschwindet, blendet
 * [fadesOutAtTop] aus; ein Scrollzustand, der hängen bleiben könnte, ist dafür nicht nötig.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun plainBarColors(): TopAppBarColors = MaterialTheme.colorScheme.background.let {
    TopAppBarDefaults.topAppBarColors(containerColor = it, scrolledContainerColor = it)
}

/** Lässt den Inhalt an der Oberkante weich auslaufen. Wird nur gemalt und fängt nichts ab. */
@Composable
fun Modifier.fadesOutAtTop(): Modifier {
    val ground = MaterialTheme.colorScheme.background
    return drawWithCache {
        val height = TopFadeHeight.toPx()
        val fade = fadeBrush(ground, 0f, height)
        onDrawWithContent {
            drawContent()
            drawRect(fade, size = Size(size.width, height))
        }
    }
}

/**
 * Grund einer angehefteten Zeile: deckend, und darunter läuft der Inhalt ebenso weich aus wie
 * unter der Kopfleiste.
 */
@Composable
fun Modifier.fadesOutBelow(height: Dp = TopFadeHeight): Modifier {
    val ground = MaterialTheme.colorScheme.background
    return drawWithCache {
        val full = size.height + height.toPx()
        val fade = fadeBrush(ground, size.height, full)
        onDrawWithContent {
            // Pinselstopps über 0 und 1 hinaus füllen weiter: oben deckend, unten nichts.
            drawRect(fade, size = Size(size.width, full))
            drawContent()
        }
    }
}

/** Gleichmäßig weich statt linear: Ein gerader Verlauf hätte sichtbare Kanten. */
private fun fadeBrush(ground: Color, from: Float, to: Float) = Brush.verticalGradient(
    0f to ground,
    0.25f to ground.copy(alpha = 0.84f),
    0.5f to ground.copy(alpha = 0.5f),
    0.75f to ground.copy(alpha = 0.16f),
    1f to ground.copy(alpha = 0f),
    startY = from, endY = to
)
