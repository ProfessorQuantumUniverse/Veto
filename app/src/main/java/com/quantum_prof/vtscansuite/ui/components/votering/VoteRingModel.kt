// ui/components/votering/VoteRingModel.kt
package com.quantum_prof.vtscansuite.ui.components.votering

import com.quantum_prof.vtscansuite.data.model.AnalysisStats
import com.quantum_prof.vtscansuite.data.model.EngineResult
import kotlin.math.roundToInt

/**
 * Die Logik hinter dem Stimmenring, ohne Compose und Android: Welche Engine stimmt wie,
 * in welcher Reihenfolge, und was davon im Mini-Ring übrig bleibt.
 */
enum class Vote {
    /** `malicious` */
    VETO,

    /** `suspicious` */
    DOUBT,

    /** `harmless` oder `undetected`: kein Einwand, aber auch keine Garantie. */
    CLEAR,

    /** Die Engine konnte nichts sagen: nicht unterstützt, Zeitüberschreitung, Fehler. */
    ABSTAINED,

    /** Noch kein Ergebnis. */
    OPEN;

    /** Einwände stehen nach außen. */
    val isRaised: Boolean get() = this == VETO || this == DOUBT

    companion object {
        /** Unbekannte Kategorien gelten als Enthaltung – nie als Freispruch. */
        fun of(category: String): Vote = when (category) {
            "malicious" -> VETO
            "suspicious" -> DOUBT
            "harmless", "undetected" -> CLEAR
            else -> ABSTAINED
        }
    }
}

/** Eine Stimme. [engine] ist leer, wenn VirusTotal nur Summen geliefert hat. */
data class Ballot(val engine: String, val vote: Vote)

/** Auszählung eines Rings. */
data class VoteTally(
    val vetoes: Int = 0,
    val doubts: Int = 0,
    val clear: Int = 0,
    val abstained: Int = 0
) {
    /** Ohne Enthaltungen, wie [AnalysisStats.total]. */
    val total: Int get() = vetoes + doubts + clear
}

fun tallyOf(votes: List<Vote>) = VoteTally(
    vetoes = votes.count { it == Vote.VETO },
    doubts = votes.count { it == Vote.DOUBT },
    clear = votes.count { it == Vote.CLEAR },
    abstained = votes.count { it == Vote.ABSTAINED }
)

fun AnalysisStats.toTally() = VoteTally(
    vetoes = malicious,
    doubts = suspicious,
    clear = harmless + undetected,
    abstained = typeUnsupported + timeout + confirmedTimeout + failure
)

private const val VOTE_LETTERS = "VDCAO"

/** Ein Ring in Kurzform, ein Buchstabe pro Platz: „CCVCA“. */
fun lettersOf(ballots: List<Ballot>): String = ballots.joinToString("") { VOTE_LETTERS[it.vote.ordinal].toString() }

/** Gegenstück zu [lettersOf]; null, wenn etwas Unbekanntes darin steht. */
fun ballotsFrom(letters: String): List<Ballot>? = letters.map { letter ->
    Ballot("", Vote.entries.getOrNull(VOTE_LETTERS.indexOf(letter)) ?: return null)
}

/** So viele blasse Punkte zeigt der Ring, solange niemand abgestimmt hat. */
const val OPEN_SEATS = 72

/**
 * Die Stimmen eines Berichts in Ringreihenfolge: alphabetisch nach Engine, damit jede
 * Engine von Bericht zu Bericht möglichst denselben Platz behält.
 *
 * Zahlen und Ring dürfen sich nie widersprechen. Passen die Einzelergebnisse nicht zu den
 * Summen (oder fehlen sie), entsteht der Ring deshalb aus den Summen, dann ohne Namen.
 */
fun ballotsOf(results: Collection<EngineResult>, stats: AnalysisStats): List<Ballot> {
    val named = results
        .map { Ballot(it.engineName, Vote.of(it.category)) }
        .sortedWith(compareBy({ it.engine.lowercase() }, { it.engine }))
    val tally = stats.toTally()
    val counted = tallyOf(named.map { it.vote })
    val matches = counted.vetoes == tally.vetoes &&
        counted.doubts == tally.doubts && counted.clear == tally.clear
    if (named.isNotEmpty() && matches) return named

    val anonymous = buildList {
        repeat(tally.vetoes) { add(Ballot("", Vote.VETO)) }
        repeat(tally.doubts) { add(Ballot("", Vote.DOUBT)) }
        repeat(tally.clear) { add(Ballot("", Vote.CLEAR)) }
        repeat(tally.abstained) { add(Ballot("", Vote.ABSTAINED)) }
    }
    return anonymous.ifEmpty { List(OPEN_SEATS) { Ballot("", Vote.OPEN) } }
}

/**
 * Ein Stück des Rings in Grad, im Uhrzeigersinn ab 12 Uhr. [start] liegt in 0..<360,
 * das Ende darf über 360 hinausgehen.
 */
data class RingArc(val start: Float, val sweep: Float, val vote: Vote) {
    val end: Float get() = start + sweep
}

/**
 * Was aus dem Mini-Ring heraussteht: höchstens so viele Plätze, dass jeder mindestens
 * [minSweep] Grad breit ist, benachbarte gleiche als ein Bogen. Dadurch sind auch die Lücken
 * dazwischen nie schmaler, und 40 von 70 Vetos sehen nicht nach Einstimmigkeit aus.
 */
fun miniArcs(votes: List<Vote>, minSweep: Float): List<RingArc> {
    if (votes.isEmpty()) return emptyList()
    val raised = votes.map { if (it.isRaised) it else Vote.CLEAR }
    val seats = condense(raised, (360f / minSweep).toInt().coerceAtLeast(1))
    return (runsOf(seats, Vote.VETO) + runsOf(seats, Vote.DOUBT)).sortedBy { it.start }
}

/** So viele benachbarte Plätze teilen sich beim Zusammenfassen einen Anteil. */
private const val SECTOR = 4

/**
 * Fasst [votes] auf höchstens [slots] Plätze zusammen, ohne die Reihenfolge zu verlieren.
 *
 * Seltene Stimmen behalten jede ihren Platz. Häufige werden anteilig verteilt: Je Sektor
 * entsteht ein zusammenhängendes Stück, so breit wie ihr Anteil dort. Vetos kommen zuerst
 * dran, und was es gibt, bleibt mit mindestens einem Platz sichtbar.
 */
fun condense(votes: List<Vote>, slots: Int): List<Vote> {
    val n = votes.size
    if (n <= slots) return votes
    val result = arrayOfNulls<Vote>(slots)
    for (vote in listOf(Vote.VETO, Vote.DOUBT, Vote.ABSTAINED, Vote.OPEN)) {
        val count = votes.count { it == vote }
        if (count == 0) continue
        if (count == n) return List(slots) { vote }
        val density = IntArray(slots)
        votes.forEachIndexed { i, v -> if (v == vote) density[i * slots / n]++ }

        if (count <= slots / SECTOR) {
            for (slot in 0 until slots) if (density[slot] > 0 && result[slot] == null) result[slot] = vote
        } else {
            var carry = 0f
            for (from in 0 until slots step SECTOR) {
                val sector = from until minOf(from + SECTOR, slots)
                val share = sector.sumOf { density[it] } * slots.toFloat() / n + carry
                val width = share.roundToInt().coerceIn(0, sector.count())
                carry = share - width
                if (width == 0) continue
                val start = (sector.first..sector.last + 1 - width).maxBy { first ->
                    (first until first + width).sumOf { if (result[it] == null) density[it] else -n }
                }
                for (slot in start until start + width) if (result[slot] == null) result[slot] = vote
            }
        }
        if (vote !in result) {
            (0 until slots).filter { result[it] == null }.maxByOrNull { density[it] }?.let { result[it] = vote }
        }
    }
    return result.map { it ?: Vote.CLEAR }
}

/** Zusammenhängende Plätze mit derselben Stimme, auch über 12 Uhr hinweg. */
private fun runsOf(votes: List<Vote>, vote: Vote): List<RingArc> {
    val n = votes.size
    if (votes.all { it == vote }) return listOf(RingArc(0f, 360f, vote))
    val pitch = 360f / n
    return votes.indices
        .filter { votes[it] == vote && votes[(it + n - 1) % n] != vote }
        .map { first ->
            var length = 1
            while (votes[(first + length) % n] == vote) length++
            RingArc(first * pitch, length * pitch, vote)
        }
}
