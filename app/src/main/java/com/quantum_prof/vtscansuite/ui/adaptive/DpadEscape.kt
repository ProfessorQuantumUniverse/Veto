// ui/adaptive/DpadEscape.kt
package com.quantum_prof.vtscansuite.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager

/**
 * Für einzeilige Textfelder: die Pfeiltasten der Fernbedienung verlassen das Feld.
 *
 * Ein Compose-Textfeld verbraucht die Pfeiltasten für den Cursor, auch wenn es nur eine Zeile
 * hat. Mit der Fernbedienung kam man aus einem fokussierten Feld deshalb nicht mehr heraus.
 *
 * - Oben und Unten verlassen das Feld überall.
 * - Links und Rechts verlassen es nur auf Fernsehern. Dort tippt man über die Bildschirmtastatur,
 *   die eigene Cursortasten hat. Auf Tablets und Telefonen mit Tastatur bleiben Links und Rechts
 *   beim Cursor, wie gewohnt.
 *
 * Findet die Fokussuche in einer Richtung nichts, bleibt die Taste beim Textfeld.
 * [down] und [up] ersetzen die normale Fokussuche, wo sie das falsche Ziel fände (etwa ein Symbol
 * im Feld selbst). Gibt eine eigene Funktion `true` zurück, ist die Taste erledigt.
 */
@Composable
fun Modifier.dpadEscape(
    down: (() -> Boolean)? = null,
    up: (() -> Boolean)? = null
): Modifier {
    val focusManager = LocalFocusManager.current
    val horizontal = rememberAdaptiveInfo().isTelevision
    return onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (event.key) {
            Key.DirectionDown -> down?.invoke() ?: focusManager.moveFocus(FocusDirection.Down)
            Key.DirectionUp -> up?.invoke() ?: focusManager.moveFocus(FocusDirection.Up)
            Key.DirectionLeft -> horizontal && focusManager.moveFocus(FocusDirection.Left)
            Key.DirectionRight -> horizontal && focusManager.moveFocus(FocusDirection.Right)
            else -> false
        }
    }
}
