// ui/adaptive/FocusRing.kt
package com.quantum_prof.vtscansuite.ui.adaptive

import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Sichtbarer Fokusrahmen für Bedienung ohne Touch (Fernbedienung, Tastatur): Der Rahmen
 * erscheint nur, solange das Element oder eines seiner Kinder den Fokus hat. Auf einem
 * Touchscreen ändert sich nichts, solange nichts fokussiert ist.
 *
 * Der Modifier muss **vor** dem fokussierbaren Element in der Kette stehen (beim [androidx.compose.material3.Card]
 * also im `modifier`-Parameter), sonst sieht er dessen Fokus nicht.
 */
@Composable
fun Modifier.focusRing(shape: Shape = MaterialTheme.shapes.large): Modifier {
    var focused by remember { mutableStateOf(false) }
    val color = MaterialTheme.colorScheme.primary
    return this
        .onFocusChanged { focused = it.hasFocus }
        .then(if (focused) Modifier.border(FOCUS_RING_WIDTH, color, shape) else Modifier)
}

private val FOCUS_RING_WIDTH = 3.dp
