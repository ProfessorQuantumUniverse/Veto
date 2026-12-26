// ui/components/votering/RingTimeline.kt
package com.quantum_prof.vtscansuite.ui.components.votering

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Die Dramaturgie des Urteils in Millisekunden, als reine Funktionen der Zeit: Stille, die
 * Stimmen rasten reihum ein, dann schließt sich der Ring oder die Vetos springen heraus.
 *
 * Bis [CAST_END] sehen alle abgegebenen Stimmen gleich aus. Das Urteil verrät sich nicht vorher.
 */
object RingTimeline {
    const val QUIET = 250f
    const val CAST = 600f
    const val CAST_END = QUIET + CAST
    const val VERDICT = 400f
    const val END = CAST_END + VERDICT

    /** Mehr Schläge fühlen sich nicht nach mehr Vetos an, nur nach Lärm. */
    const val MAX_HITS = 3

    private const val SEAT = 140f
    private const val SPRING = 280f

    /** 0 = blasser Punkt, 1 = eingerastet. Reihum ab 12 Uhr. */
    fun seated(index: Int, count: Int, time: Float): Float {
        val start = QUIET + (CAST - SEAT) * index / count.coerceAtLeast(1)
        return easeOut((time - start) / SEAT)
    }

    /**
     * Wie weit das [rank]-te von [count] Vetos heraussteht. Federt über 1 hinaus und ruht
     * spätestens bei [END] genau auf 1.
     */
    fun raised(rank: Int, count: Int, time: Float): Float {
        val x = (time - raiseStart(rank, count)) / SPRING
        return when {
            x <= 0f -> 0f
            x >= 1f -> 1f
            else -> 1f - exp(-5f * x) * cos(2.5f * PI.toFloat() * x) * (1f - x * x)
        }
    }

    private fun raiseStart(rank: Int, count: Int): Float =
        if (count <= 1) CAST_END else CAST_END + (VERDICT - SPRING) * rank / (count - 1)

    /** Ohne Einwände: die Lücken gehen einmal zu und atmen wieder auf. 1 = ganz geschlossen. */
    fun closing(time: Float): Float {
        val x = ((time - CAST_END) / VERDICT).coerceIn(0f, 1f)
        return sin(PI.toFloat() * x.pow(0.7f))
    }

    /** Farbe der Karte und Texte: 0 = neutral, 1 = Urteil. */
    fun verdict(time: Float): Float = easeOut((time - CAST_END) / 300f)

    /** Zeitpunkte der harten Schläge, jeweils mit einem herausspringenden Veto. */
    fun hits(vetoes: Int): List<Float> {
        val hits = vetoes.coerceIn(0, MAX_HITS)
        return List(hits) { CAST_END + 110f * it }
    }

    private fun easeOut(x: Float): Float = 1f - (1f - x.coerceIn(0f, 1f)).pow(3)
}
