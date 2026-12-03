// ui/dashboard/HomeCards.kt
package com.quantum_prof.vtscansuite.ui.dashboard

/**
 * Die Karten der Startseite und die Bereiche, die sie öffnen, in Anzeigereihenfolge. Ohne
 * Oberfläche, damit die Fokus-Rückkehr testbar ist: wer mit "Zurück" auf die Startseite kommt,
 * landet wieder auf der Karte, über die er den Bereich geöffnet hat.
 */
object HomeCards {
    val screens: List<DashboardSubScreen> = listOf(
        DashboardSubScreen.UrlScan,
        DashboardSubScreen.CustomFileScan,
        DashboardSubScreen.InstalledApps,
        DashboardSubScreen.SavedScans
    )

    /** Kein Ziel: es wird kein Fokus gesetzt. */
    const val NONE = -1

    /** Die Karte, die [screen] öffnet, oder [NONE], wenn keine Karte dorthin führt. */
    fun indexOf(screen: DashboardSubScreen): Int = screens.indexOf(screen)

    /**
     * Wohin der Fokus nach "Zurück" auf die Startseite geht: die zuletzt benutzte Karte, sofern
     * es eine gültige ist und wirklich auf die Startseite zurückgekehrt wurde.
     */
    fun restoreTarget(destination: DashboardSubScreen, lastCard: Int): Int =
        if (destination == DashboardSubScreen.Home && lastCard in screens.indices) lastCard else NONE

    /**
     * Wartezeit, bevor nach einem Bildschirmwechsel der Fokus gesetzt wird. Der alte Inhalt blendet
     * in 90 ms aus (siehe `fadeThrough`); erst danach gibt es nur noch das neue Ziel.
     */
    const val FOCUS_AFTER_TRANSITION_MS = 150L

    /** Nachfassen, bis der Fokus wirklich angekommen ist: höchstens so oft, in diesem Abstand. */
    const val FOCUS_ATTEMPTS = 8
    const val FOCUS_RETRY_MS = 120L
}
