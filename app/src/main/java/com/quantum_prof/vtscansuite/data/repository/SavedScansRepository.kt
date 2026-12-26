// data/repository/SavedScansRepository.kt
package com.quantum_prof.vtscansuite.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quantum_prof.vtscansuite.data.model.SavedScan
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.savedScansStore by preferencesDataStore(name = "saved_scans")

@Singleton
class SavedScansRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private val key = stringPreferencesKey("scans_json")
    private val serializer = ListSerializer(SavedScan.serializer())
    private val maxEntries = 100

    val savedScans: Flow<List<SavedScan>> = context.savedScansStore.data.map { prefs ->
        decode(prefs[key])
    }

    /** Fügt einen Scan hinzu oder ersetzt einen bestehenden mit gleicher ID (Position bleibt erhalten). */
    suspend fun upsert(scan: SavedScan) {
        context.savedScansStore.edit { prefs ->
            val current = decode(prefs[key])
            val idx = current.indexOfFirst { it.id == scan.id }
            val updated = if (idx >= 0) {
                current.toMutableList().also { it[idx] = scan }
            } else {
                listOf(scan) + current
            }
            prefs[key] = json.encodeToString(serializer, updated.take(maxEntries))
        }
    }

    /**
     * Merkt sich einen Scan oder vergisst ihn wieder. Der Speicher entscheidet, nicht die Anzeige:
     * Die hinkt bei schnellem Doppeltippen hinterher.
     */
    suspend fun toggle(scan: SavedScan) {
        context.savedScansStore.edit { prefs ->
            val current = decode(prefs[key])
            val without = current.filterNot { it.id == scan.id }
            val updated = if (without.size < current.size) without else listOf(scan) + current
            prefs[key] = json.encodeToString(serializer, updated.take(maxEntries))
        }
    }

    /** Entfernt einen Scan und sagt, an welcher Stelle er stand; -1, wenn es ihn nicht gab. */
    suspend fun remove(id: String): Int {
        var index = -1
        context.savedScansStore.edit { prefs ->
            val current = decode(prefs[key])
            index = current.indexOfFirst { it.id == id }
            if (index >= 0) prefs[key] = json.encodeToString(serializer, current.filterNot { it.id == id })
        }
        return index
    }

    /** Nimmt [remove] zurück: derselbe Scan an derselben Stelle. */
    suspend fun restore(scan: SavedScan, index: Int) {
        context.savedScansStore.edit { prefs ->
            val current = decode(prefs[key])
            // Inzwischen neu gespeichert: Die neuere Fassung bleibt.
            if (current.any { it.id == scan.id }) return@edit
            val updated = current.toMutableList().apply { add(index.coerceIn(0, size), scan) }
            prefs[key] = json.encodeToString(serializer, updated)
        }
    }

    private fun decode(raw: String?): List<SavedScan> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString(serializer, raw) }.getOrDefault(emptyList())
    }
}
