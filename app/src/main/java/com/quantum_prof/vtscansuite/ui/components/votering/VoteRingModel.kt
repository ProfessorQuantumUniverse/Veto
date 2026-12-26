// ui/components/votering/VoteRingModel.kt
package com.quantum_prof.vtscansuite.ui.components.votering

import com.quantum_prof.vtscansuite.data.model.AnalysisStats
import com.quantum_prof.vtscansuite.data.model.EngineResult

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
 * Was aus dem Mini-Ring heraussteht. Benachbarte gleiche Stimmen werden ein Stück, jedes
 * Stück ist mindestens [minSweep] Grad breit, und was sich dadurch berührt, verschmilzt.
 * Überdecken sich Veto und Verdacht, gewinnt das Veto.
 */
fun miniArcs(votes: List<Vote>, minSweep: Float): List<RingArc> {
    val vetoes = mergeOnCircle(runsOf(votes, Vote.VETO, minSweep))
    val doubts = mergeOnCircle(runsOf(votes, Vote.DOUBT, minSweep))
        .flatMap { doubt -> doubt.without(vetoes) }
    return (vetoes + doubts).sortedBy { it.start }
}

/** Zusammenhängende Plätze mit derselben Stimme, auch über 12 Uhr hinweg. */
private fun runsOf(votes: List<Vote>, vote: Vote, minSweep: Float): List<RingArc> {
    val n = votes.size
    if (n == 0) return emptyList()
    if (votes.all { it == vote }) return listOf(RingArc(0f, 360f, vote))
    val pitch = 360f / n
    return votes.indices
        .filter { votes[it] == vote && votes[(it + n - 1) % n] != vote }
        .map { first ->
            var length = 1
            while (votes[(first + length) % n] == vote) length++
            val sweep = (length * pitch).coerceIn(minOf(minSweep, 360f), 360f)
            val center = (first + length / 2f) * pitch
            RingArc((center - sweep / 2f).mod(360f), sweep, vote)
        }
}

private fun mergeOnCircle(arcs: List<RingArc>): List<RingArc> {
    if (arcs.size < 2) return arcs
    val merged = mutableListOf<RingArc>()
    for (arc in arcs.sortedBy { it.start }) {
        val last = merged.lastOrNull()
        if (last != null && arc.start <= last.end + EPSILON) {
            merged[merged.lastIndex] = last.copy(sweep = maxOf(last.end, arc.end) - last.start)
        } else {
            merged += arc
        }
    }
    // Das letzte Stück kann über 12 Uhr hinaus in die ersten hineinreichen.
    while (merged.size > 1 && merged.last().end - 360f >= merged.first().start - EPSILON) {
        val first = merged.removeAt(0)
        val last = merged.removeAt(merged.lastIndex)
        merged += last.copy(sweep = maxOf(last.end, first.end + 360f) - last.start)
    }
    return merged.map { if (it.sweep >= 360f - EPSILON) RingArc(0f, 360f, it.vote) else it }
}

private fun RingArc.without(others: List<RingArc>): List<RingArc> {
    var rest = listOf(start to end)
    for (other in others) for (turn in listOf(-360f, 0f, 360f)) {
        val from = other.start + turn
        val to = other.end + turn
        rest = rest.flatMap { (a, b) -> listOf(a to minOf(b, from), maxOf(a, to) to b) }
            .filter { (a, b) -> b - a > EPSILON }
    }
    return rest.map { (a, b) -> RingArc(a.mod(360f), b - a, vote) }
}

private const val EPSILON = 0.01f
