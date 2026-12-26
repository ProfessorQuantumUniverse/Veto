// data/repository/StoredLists.kt
package com.quantum_prof.vtscansuite.data.repository

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray

/**
 * Ist eine Datei auf dem Speicher zerstört, ist ihr Inhalt ohnehin verloren. Ohne das hier
 * stürzte die App danach bei jedem Start ab.
 */
internal val StartEmpty = ReplaceFileCorruptionHandler { emptyPreferences() }

/** @param unreadable Einträge im Rohtext, die sich nicht lesen ließen. */
internal class StoredList<T>(val items: List<T>, val unreadable: String?)

/** Liest eine gespeicherte Liste. Ein kaputter Eintrag kostet nur sich selbst, nicht alle anderen. */
internal fun <T> Json.readList(list: KSerializer<List<T>>, item: KSerializer<T>, raw: String?): StoredList<T> {
    if (raw.isNullOrBlank()) return StoredList(emptyList(), null)
    runCatching { return StoredList(decodeFromString(list, raw), null) }
    val entries = runCatching { parseToJsonElement(raw) as JsonArray }.getOrNull() ?: return StoredList(emptyList(), raw)
    val read = entries.map { entry -> entry to runCatching { decodeFromJsonElement(item, entry) }.getOrNull() }
    return StoredList(read.mapNotNull { it.second }, JsonArray(read.filter { it.second == null }.map { it.first }).toString())
}
