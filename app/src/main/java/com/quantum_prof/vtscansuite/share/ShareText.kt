// share/ShareText.kt
package com.quantum_prof.vtscansuite.share

import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.scan.ScanManager
import com.quantum_prof.vtscansuite.ui.components.votering.toTally
import com.quantum_prof.vtscansuite.ui.wording.Words

/** Worum es im Bericht geht: ein Dateiname oder eine entschärfte Adresse. */
data class ShareTarget(val text: String, val isLink: Boolean)

/** Was auf dem Teilen-Bild stehen könnte; null, wenn es nichts Lesbares gibt. */
fun shareTargetOf(report: FileReportResponse, label: String): ShareTarget? {
    val attr = report.data.attributes
    attr.url?.takeIf { it.isNotBlank() }?.let { return ShareTarget(shortened(it), isLink = true) }
    val name = listOf(label, attr.meaningfulName.orEmpty())
        .firstOrNull { it.isNotBlank() && it != report.data.id && it != attr.sha256 } ?: return null
    return ShareTarget(ScanManager.readableFileName(name), isLink = false)
}

/**
 * Eine Adresse, die niemand mehr versehentlich antippt: `hxxps://example[.]com/login`. Jeder Punkt
 * zählt, denn auch in Pfad und Parametern können Adressen stecken.
 */
fun defanged(url: String): String = url.trim()
    .filterNot { it.isISOControl() || it.category == CharCategory.FORMAT }
    .replace(Regex("^http", RegexOption.IGNORE_CASE), "hxxp")
    .replace(".", "[.]")

/** So viel vom Rechnernamen passt mit entschärften Punkten in eine Zeile des Bildes. */
private const val HOST_LENGTH = 30

/**
 * Entschärft und für das Bild gekürzt: ohne Zugangsdaten und Parameter, denn darin stehen oft
 * persönliche Kennungen. Ein überlanger Name behält sein Ende. Dort steht, wem er gehört:
 * `paypal.com.….evil.example`.
 */
private fun shortened(url: String): String {
    val scheme = url.trim().substringBefore("://", "")
    val rest = url.trim().substringAfter("://").substringBefore('?').substringBefore('#')
    val host = rest.substringBefore('/').substringAfterLast('@')
    val path = rest.substringAfter('/', "").let { if (it.isEmpty()) "" else "/$it" }
    val end = host.takeLast(HOST_LENGTH)
    // Lieber ein ganzer Teil weniger als ein halber, aber nie nur die Endung.
    val shown = if (end == host) host else "…" + (end.substringAfter('.').takeIf { '.' in it } ?: end)
    return defanged((if (scheme.isEmpty()) "" else "$scheme://") + shown + path)
}

/** Der Bericht als Text. Dieselben Zahlen in beiden Sprachen. */
internal fun shareText(report: FileReportResponse, words: Words): String {
    val attr = report.data.attributes
    val stats = attr.lastAnalysisStats
    val verdict = words.verdict(stats.toTally())
    return buildString {
        appendLine("Veto: Analysis report")
        appendLine("Result: ${verdict.title}. ${listOfNotNull(verdict.headline, verdict.detail).joinToString(" ")}")
        appendLine("Engines: ${stats.malicious} malicious, ${stats.suspicious} suspicious, ${stats.total} in total")
        // Wovor die Engines warnen, soll beim Empfänger kein Link zum Antippen sein.
        attr.url?.let { appendLine("URL: ${if (stats.malicious + stats.suspicious > 0) defanged(it) else it}") }
        attr.meaningfulName?.let { appendLine("File: $it") }
        if (attr.url == null) appendLine("SHA-256: ${attr.sha256 ?: report.data.id}")
        attr.popularThreatClassification?.suggestedThreatLabel?.let { appendLine("Label: $it") }
    }
}
