// data/repository/ApiBudgetRepository.kt
package com.quantum_prof.vtscansuite.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mitgezählte VirusTotal-Anfragen des laufenden Tages.
 *
 * Grundlage ist eine lokale Zählung. Zusätzlich gleicht [applyServerQuota] sie mit dem
 * Stand ab, den VirusTotal selbst führt (GET /users/{key}): Dann stimmen auch Anfragen von
 * anderen Geräten, und Premium-Schlüssel bekommen ihr echtes Limit statt 500. Gezählt wird beim
 * Absenden, und der Zähler springt zur selben Zeit zurück wie das Kontingent bei
 * VirusTotal, nämlich um Mitternacht UTC.
 */
@Singleton
class ApiBudgetRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val dayKey = stringPreferencesKey("day_utc")
    private val usedKey = intPreferencesKey("used_today")
    private val limitKey = intPreferencesKey("daily_limit")

    val usedToday: Flow<Int> = context.budgetStore.data.map { preferences ->
        if (preferences[dayKey] == todayUtc()) preferences[usedKey] ?: 0 else 0
    }

    /** Tageslimit laut letztem Abgleich, sonst das des kostenlosen Schlüssels. */
    val dailyLimit: Flow<Int> = context.budgetStore.data.map { preferences ->
        preferences[limitKey] ?: DAILY_LIMIT
    }

    /**
     * Übernimmt den Stand von VirusTotal. Er ersetzt die lokale Zählung des Tages; die zählt
     * danach von dort aus weiter, bis zum nächsten Abgleich.
     */
    suspend fun applyServerQuota(used: Int, allowed: Int) {
        context.budgetStore.edit { preferences ->
            preferences[dayKey] = todayUtc()
            preferences[usedKey] = used
            preferences[limitKey] = allowed
        }
    }

    /** Nach einem Schlüsselwechsel gilt das gemerkte Limit nicht mehr. */
    suspend fun resetServerQuota() {
        context.budgetStore.edit { preferences -> preferences.remove(limitKey) }
    }

    /** Zeitpunkte der letzten Anfragen, nur im Speicher. */
    private val recent = ArrayDeque<Long>()

    /** Wann nach eigener Zählung wieder eine Anfrage frei ist; null, wenn schon jetzt. */
    fun nextRequestAt(now: Long = System.currentTimeMillis()): Long? =
        synchronized(recent) { nextRequestAt(recent.toList(), now) }

    /** Aus dem Netzwerk-Interceptor aufgerufen; darf nicht blockieren. */
    fun recordRequest() {
        synchronized(recent) {
            recent.addLast(System.currentTimeMillis())
            while (recent.size > PER_MINUTE_LIMIT) recent.removeFirst()
        }
        scope.launch { record() }
    }

    private suspend fun record() {
        val today = todayUtc()
        context.budgetStore.edit { preferences ->
            val used = if (preferences[dayKey] == today) preferences[usedKey] ?: 0 else 0
            preferences[dayKey] = today
            preferences[usedKey] = used + 1
        }
    }

    private fun todayUtc(): String = LocalDate.now(ZoneOffset.UTC).toString()

    companion object {
        /** Free-Tier: 500 Anfragen pro Tag (Vorgabe, bis der erste Abgleich das echte Limit kennt) ... */
        const val DAILY_LIMIT = 500

        /** ... und 4 pro Minute. */
        const val PER_MINUTE_LIMIT = 4

        /** Abstand zwischen zwei Abfragen im Sammellauf, mit etwas Luft. */
        const val MIN_INTERVAL_MS = 16_000L

        /** So viele Apps nimmt sich ein Sammellauf höchstens vor. */
        const val MAX_PER_RUN = 100

        private const val MINUTE_MS = 60_000L

        /** Die viertletzte Anfrage muss eine Minute her sein, bevor die nächste durchgeht. */
        fun nextRequestAt(requests: List<Long>, now: Long): Long? =
            requests.takeLast(PER_MINUTE_LIMIT)
                .takeIf { it.size == PER_MINUTE_LIMIT }
                ?.let { it.first() + MINUTE_MS }
                ?.takeIf { it > now }

        fun remaining(usedToday: Int, dailyLimit: Int = DAILY_LIMIT): Int = (dailyLimit - usedToday).coerceAtLeast(0)
    }
}

private val Context.budgetStore by preferencesDataStore(name = "api_budget", corruptionHandler = StartEmpty)
