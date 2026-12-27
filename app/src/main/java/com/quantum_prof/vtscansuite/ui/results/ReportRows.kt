// ui/results/ReportRows.kt
package com.quantum_prof.vtscansuite.ui.results

import com.quantum_prof.vtscansuite.data.model.EngineResult
import com.quantum_prof.vtscansuite.data.model.ReportAttributes
import com.quantum_prof.vtscansuite.ui.components.votering.Vote

/** Die Teile eines Berichts. Ihre Reihenfolge beantwortet Fragen, die wichtigste zuerst. */
enum class ReportPart {
    MODE,

    // Was ist das Ergebnis, und was soll ich tun?
    VERDICT, IMITATION, INSTALLED,

    // Wer hat Einwände und welche?
    OBJECTIONS, SHOW_ALL,

    // Wie haben alle abgestimmt?
    VOTES, OTHERS, THREAT,

    // Was wurde geprüft?
    SUBJECT,

    HISTORY, COMMENTS,

    // Technik, nur in „Detailed“ und zugeklappt.
    FILE, LINK, WEBSITE, ANDROID, BEHAVIOR, FINGERPRINTS, EXTRA,

    BROWSER
}

/** Eine Zeile des Berichts: ein Teil oder die Engine, die darunter steht. */
data class ReportRow(val part: ReportPart, val engine: EngineResult? = null) {
    val key: String get() = engine?.let { "engine ${it.engineName}" } ?: part.name
}

/** Was im Bericht gerade aufgeklappt oder überhaupt vorhanden ist. */
data class ReportView(
    val isDetailed: Boolean = false,
    val isInstalled: Boolean = false,
    val showCommunity: Boolean = true,
    val hasWebsite: Boolean = false,
    val hasExtra: Boolean = false,
    val allObjections: Boolean = false,
    val showOthers: Boolean = false
)

/** So viele Einwände stehen gleich da, sind es mehr, folgt ein Knopf für die übrigen. */
const val FIRST_OBJECTIONS = 5

/** Wer Einwände hat: Vetos zuerst, darin alphabetisch. */
fun objectionsOf(attr: ReportAttributes): List<EngineResult> = attr.lastAnalysisResults.values
    .filter { Vote.of(it.category).isRaised }
    .sortedWith(compareBy({ Vote.of(it.category) }, { it.engineName.lowercase() }))

/** Alle anderen Engines, in der Reihenfolge des Rings. */
fun othersOf(attr: ReportAttributes): List<EngineResult> = attr.lastAnalysisResults.values
    .filterNot { Vote.of(it.category).isRaised }
    .sortedBy { it.engineName.lowercase() }

/** Der ganze Bericht von oben nach unten. Auch der Sprung vom Ring zur Engine zählt hier ab. */
fun reportRows(attr: ReportAttributes, view: ReportView): List<ReportRow> = buildList {
    fun add(part: ReportPart) = add(ReportRow(part))
    val objections = objectionsOf(attr)
    val others = othersOf(attr)
    val stats = attr.lastAnalysisStats

    add(ReportPart.MODE)
    add(ReportPart.VERDICT)
    if (imitationsOf(attr.targetedBrand).isNotEmpty()) add(ReportPart.IMITATION)
    if (view.isInstalled && stats.malicious + stats.suspicious > 0) add(ReportPart.INSTALLED)

    if (objections.isNotEmpty()) {
        add(ReportPart.OBJECTIONS)
        // Ein Knopf für eine einzige Zeile lohnt nicht.
        val isCut = !view.allObjections && objections.size > FIRST_OBJECTIONS + 1
        (if (isCut) objections.take(FIRST_OBJECTIONS) else objections)
            .forEach { add(ReportRow(ReportPart.OBJECTIONS, it)) }
        if (isCut) add(ReportPart.SHOW_ALL)
    }

    if (stats.total > 0) add(ReportPart.VOTES)
    if (others.isNotEmpty()) {
        add(ReportPart.OTHERS)
        if (view.showOthers) others.forEach { add(ReportRow(ReportPart.OTHERS, it)) }
    }
    if (view.isDetailed && attr.popularThreatClassification != null) add(ReportPart.THREAT)

    add(ReportPart.SUBJECT)
    if (attr.firstSubmissionDate != null || attr.lastAnalysisDate != null) add(ReportPart.HISTORY)
    if (view.showCommunity) add(ReportPart.COMMENTS)

    if (view.isDetailed) {
        if (attr.url != null) {
            add(ReportPart.LINK)
            if (view.hasWebsite) add(ReportPart.WEBSITE)
        } else {
            add(ReportPart.FILE)
        }
        if (attr.androguard != null) add(ReportPart.ANDROID)
        if (attr.sandboxVerdicts.isNotEmpty() || attr.crowdsourcedYaraResults.isNotEmpty()) add(ReportPart.BEHAVIOR)
        if (attr.url == null) add(ReportPart.FINGERPRINTS)
        if (view.hasExtra) add(ReportPart.EXTRA)
    }
    add(ReportPart.BROWSER)
}
