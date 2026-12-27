// ui/results/LinkFacts.kt
package com.quantum_prof.vtscansuite.ui.results

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.LocalDate
import java.time.ZoneOffset

// Felder, deren Aufbau VirusTotal nur grob beschreibt. Passt etwas nicht, fehlt nur diese eine
// Angabe: Ein ganzer Bericht darf daran nie scheitern.

/** Eine Marke, die eine Seite nachahmt, und die Engines, die das melden. */
data class Imitation(val brand: String, val engines: List<String>)

fun imitationsOf(targetedBrand: JsonElement?): List<Imitation> = (targetedBrand as? JsonObject).orEmpty()
    .flatMap { (engine, brands) -> brands.texts().map { it to engine } }
    .groupBy({ it.first.lowercase() }, { it })
    .map { (_, named) -> Imitation(named.first().first, named.map { it.second }.distinct()) }
    .sortedByDescending { it.engines.size }

/** Ein Tracker mit seinen Kennungen und Skripten. [lastSeen] in Unix-Sekunden. */
data class Tracker(val name: String, val ids: List<String>, val scripts: List<String>, val lastSeen: Long?)

fun trackersOf(trackers: JsonElement?): List<Tracker> = (trackers as? JsonObject).orEmpty().map { (name, found) ->
    val entries = (found as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
    Tracker(
        name,
        ids = entries.flatMap { it["id"].texts() }.distinct(),
        scripts = entries.flatMap { it["url"].texts() }.distinct(),
        lastSeen = entries.mapNotNull { it["timestamp"].texts().firstOrNull()?.toLongOrNull() }.maxOrNull()
    )
}.sortedBy { it.name.lowercase() }

/** Wie sich die Seite selbst beschreibt. */
fun descriptionOf(htmlMeta: JsonElement?): String? = (htmlMeta as? JsonObject)?.let { meta ->
    listOf("description", "og:description").firstNotNullOfOrNull { wanted ->
        meta.entries.firstOrNull { it.key.equals(wanted, ignoreCase = true) }?.value.texts().firstOrNull()
    }
}

/** Wer das HTTPS-Zertifikat ausgestellt hat und wie lange es gilt, in Unix-Sekunden. */
data class Certificate(val issuer: String?, val from: Long?, val until: Long?)

fun certificateOf(certificate: JsonElement?): Certificate? {
    val c = certificate as? JsonObject ?: return null
    val issuer = c["issuer"] as? JsonObject
    val validity = c["validity"] as? JsonObject
    // „2026-03-01 08:51:43“: Der Tag genügt.
    fun day(key: String) = validity?.get(key).texts().firstOrNull()?.let { text ->
        runCatching { LocalDate.parse(text.take(10)).atTime(12, 0).toEpochSecond(ZoneOffset.UTC) }.getOrNull()
    }
    return Certificate(
        issuer = issuer?.get("O").texts().firstOrNull() ?: issuer?.get("CN").texts().firstOrNull(),
        from = day("not_before"), until = day("not_after")
    ).takeIf { it.issuer != null || it.until != null }
}

/** Ein Wert oder eine Liste davon, ohne Leeres. */
private fun JsonElement?.texts(): List<String> = when (this) {
    null, JsonNull -> emptyList()
    is JsonPrimitive -> listOf(content.trim())
    is JsonArray -> flatMap { it.texts() }
    is JsonObject -> emptyList()
}.filter { it.isNotEmpty() }
