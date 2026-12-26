// data/repository/SavedScansRepository.kt
package com.quantum_prof.vtscansuite.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quantum_prof.vtscansuite.data.model.SavedScan
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.savedScansStore by preferencesDataStore(name = "saved_scans", corruptionHandler = StartEmpty)

@Singleton
class SavedScansRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private val key = stringPreferencesKey("scans_json")

    /** Was sich beim letzten Schreiben nicht lesen ließ, etwa aus einer neueren Version. */
    private val unreadableKey = stringPreferencesKey("scans_unreadable")
    private val serializer = ListSerializer(SavedScan.serializer())
    private val maxEntries = 100

    // Hundert volle Berichte sind mehrere Megabyte: nicht auf dem Hauptthread lesen.
    val savedScans: Flow<List<SavedScan>> = context.savedScansStore.data
        .map { prefs -> json.readList(serializer, SavedScan.serializer(), prefs[key]).items }
        .flowOn(Dispatchers.Default)

    /** Ändert die Liste; null lässt alles, wie es ist. Unlesbares wird dabei nie weggeworfen. */
    private suspend fun change(transform: (List<SavedScan>) -> List<SavedScan>?) {
        context.savedScansStore.edit { prefs ->
            val stored = json.readList(serializer, SavedScan.serializer(), prefs[key])
            val updated = transform(stored.items) ?: return@edit
            stored.unreadable?.let { prefs[unreadableKey] = listOfNotNull(prefs[unreadableKey], it).joinToString("\n") }
            prefs[key] = json.encodeToString(serializer, updated)
        }
    }

    /** Ersetzt einen Bericht durch eine neuere Fassung, sofern er noch gespeichert ist. */
    suspend fun replace(scan: SavedScan) = change { current ->
        if (current.none { it.id == scan.id }) null else current.map { if (it.id == scan.id) scan else it }
    }

    /**
     * Merkt sich einen Scan oder vergisst ihn wieder. Der Speicher entscheidet, nicht die Anzeige:
     * Die hinkt bei schnellem Doppeltippen hinterher.
     */
    suspend fun toggle(scan: SavedScan) = change { current ->
        val without = current.filterNot { it.id == scan.id }
        if (without.size < current.size) without else (listOf(scan) + current).take(maxEntries)
    }

    /** Entfernt einen Scan und sagt, an welcher Stelle er stand; -1, wenn es ihn nicht gab. */
    suspend fun remove(id: String): Int {
        var index = -1
        change { current ->
            index = current.indexOfFirst { it.id == id }
            if (index < 0) null else current.filterNot { it.id == id }
        }
        return index
    }

    /** Nimmt [remove] zurück: derselbe Scan an derselben Stelle. */
    suspend fun restore(scan: SavedScan, index: Int) = change { current ->
        // Inzwischen neu gespeichert: Die neuere Fassung bleibt.
        if (current.any { it.id == scan.id }) null
        else current.toMutableList().apply { add(index.coerceIn(0, size), scan) }
    }
}
