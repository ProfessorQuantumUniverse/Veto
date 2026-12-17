// ui/results/CommentsInfo.kt
package com.quantum_prof.vtscansuite.ui.results

import com.quantum_prof.vtscansuite.data.model.CommentData

/** Stand der Community-Kommentare zu einem Bericht. Geladen wird nur auf Knopfdruck. */
sealed interface CommentsInfo {
    /** Noch nicht geladen: der Bericht zeigt den Knopf. */
    data object NotLoaded : CommentsInfo
    data object Loading : CommentsInfo
    data class Ready(val comments: List<CommentData>) : CommentsInfo
    data object Failed : CommentsInfo

    companion object {
        /** So viele Kommentare holt ein Klick. Eine Anfrage, egal wie viele es sind. */
        const val PAGE_SIZE = 10

        /** Obergrenze für die Anzeige eines einzelnen Kommentars; manche sind ganze Logdateien. */
        const val MAX_CHARS = 4_000
    }
}
