// scan/SharedUrlConsent.kt
package com.quantum_prof.vtscansuite.scan

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Eine Adresse, die eine andere App mit Veto geteilt hat, wartet hier auf die Entscheidung des
 * Nutzers. Das Teilen selbst ist keine Zustimmung: erst [confirm] gibt die Adresse zur Prüfung
 * frei, und das genau einmal. [cancel] verwirft sie, ohne dass etwas gesendet wird.
 *
 * Kommt eine neue Adresse, während noch eine wartet, ersetzt sie die alte; es wird nie mehr als
 * eine Adresse gleichzeitig angeboten.
 */
class SharedUrlConsent(private val isWebUrl: (String) -> Boolean) {

    private val _pending = MutableStateFlow<String?>(null)

    /** Die Adresse, die gerade bestätigt werden soll, oder null. */
    val pending: StateFlow<String?> = _pending.asStateFlow()

    /** Ein geteilter Text. Nur eine einzelne Webadresse wird zur Bestätigung angeboten. */
    fun offer(sharedText: String?) {
        val url = sharedText?.trim().orEmpty()
        if (url.isNotEmpty() && isWebUrl(url)) _pending.value = url
    }

    /** Die bestätigte Adresse, oder null, wenn keine (mehr) wartet. Danach wartet nichts mehr. */
    fun confirm(): String? {
        val url = _pending.value ?: return null
        // Erst leeren, dann zurückgeben: ein zweiter Tipp findet nichts mehr vor.
        return if (_pending.compareAndSet(url, null)) url else null
    }

    /** Abbrechen oder Schließen: nichts wird geprüft. */
    fun cancel() {
        _pending.value = null
    }
}
