// ui/util/Format.kt
package com.quantum_prof.vtscansuite.ui.util

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

/** Formatiert eine Bytegröße menschenlesbar (z. B. 12.4 MB). */
fun formatFileSize(bytes: Long?): String {
    if (bytes == null || bytes <= 0) return "–"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceIn(0, units.size - 1)
    val value = bytes / 1024.0.pow(digitGroups.toDouble())
    return String.format(Locale.US, "%.1f %s", value, units[digitGroups])
}

private val dateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm", Locale.US)

private val dayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

/** Formatiert einen Unix-Timestamp (Sekunden) als lesbares Datum. */
fun formatEpochSeconds(seconds: Long?): String = format(seconds, dateFormatter) ?: "–"

/** Nur der Tag; null, wenn keiner bekannt ist. */
fun formatDay(seconds: Long?): String? = format(seconds, dayFormatter)

private fun format(seconds: Long?, formatter: DateTimeFormatter): String? {
    if (seconds == null || seconds <= 0) return null
    // Ein unsinnig großer Wert aus der Antwort soll keinen Bericht abstürzen lassen.
    return runCatching { Instant.ofEpochSecond(seconds).atZone(ZoneId.systemDefault()).format(formatter) }.getOrNull()
}

/** Liest einen JsonElement-Wert defensiv als Anzeige-String. */
fun JsonElement?.asDisplayString(): String? {
    if (this == null) return null
    return (this as? JsonPrimitive)?.content
}
