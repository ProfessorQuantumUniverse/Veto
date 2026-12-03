// ui/adaptive/TvTextEntry.kt
package com.quantum_prof.vtscansuite.ui.adaptive

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import com.quantum_prof.vtscansuite.R

/**
 * Wann ein Textfeld bearbeitet wird. Auf dem Fernseher beginnt die Eingabe erst, wenn der Nutzer
 * im Feld OK drückt: sonst öffnete sich die Bildschirmtastatur schon, wenn man mit der
 * Fernbedienung nur über das Feld hinweg navigiert. Auf Telefonen und Tablets ist das Feld wie
 * bisher sofort bearbeitbar.
 */
@Stable
class TextEntryState internal constructor(val deferUntilConfirmed: Boolean) {
    /** Darf gerade getippt werden? Ohne Aufschub immer. */
    var editing by mutableStateOf(!deferUntilConfirmed)
        internal set

    /** Für `readOnly` des Textfelds: nur gesperrt, solange auf dem Fernseher nicht bestätigt wurde. */
    val readOnly: Boolean get() = deferUntilConfirmed && !editing

    /** Hat das Feld gerade den Fokus? Wird vom Modifier [textEntry] gepflegt. */
    var focused by mutableStateOf(false)
        internal set

    /** Zeigt der Fernseher gerade den Hinweis "OK drücken"? */
    val confirmHintVisible: Boolean get() = deferUntilConfirmed && focused && !editing

    internal fun start() {
        if (deferUntilConfirmed) editing = true
    }

    internal fun stop() {
        if (deferUntilConfirmed) editing = false
    }

    companion object {
        /** Die Tasten, mit denen eine Fernbedienung "OK" meldet. */
        fun isConfirmKey(key: Key): Boolean =
            key == Key.DirectionCenter || key == Key.Enter || key == Key.NumPadEnter
    }
}

@Composable
fun rememberTextEntryState(): TextEntryState {
    val tv = rememberAdaptiveInfo().isTelevision
    return remember(tv) { TextEntryState(deferUntilConfirmed = tv) }
}

/**
 * Verbindet ein Textfeld mit [state]: OK beginnt die Eingabe und öffnet die Tastatur, Fokusverlust
 * oder das Schließen der Tastatur (Zurück) beendet sie. Ohne Aufschub (Telefon, Tablet) tut der
 * Modifier nichts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Modifier.textEntry(state: TextEntryState): Modifier {
    if (!state.deferUntilConfirmed) return this
    val keyboard = LocalSoftwareKeyboardController.current
    val imeVisible = WindowInsets.isImeVisible
    var imeWasVisible by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible, state.editing) {
        if (imeVisible) imeWasVisible = true
        // Die Tastatur wurde geschlossen (Zurück oder Fertig): die Eingabe ist vorbei.
        if (!imeVisible && imeWasVisible && state.editing) {
            imeWasVisible = false
            state.stop()
        }
    }
    LaunchedEffect(state.editing) {
        if (state.editing) keyboard?.show()
    }
    return this
        .onFocusChanged {
            state.focused = it.isFocused
            if (!it.isFocused) state.stop()
        }
        .onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown && !state.editing &&
                TextEntryState.isConfirmKey(event.key)
            ) {
                state.start()
                true
            } else {
                false
            }
        }
}

/**
 * Der Hinweis unter einem Textfeld am Fernseher, solange es fokussiert ist und noch nicht
 * bearbeitet wird ("OK drücken, um zu tippen"). Sonst null: kein zusätzlicher Platz.
 */
@Composable
fun TextEntryState.confirmHint(): (@Composable () -> Unit)? =
    if (confirmHintVisible) {
        { Text(stringResource(R.string.tv_press_ok_to_type)) }
    } else {
        null
    }
