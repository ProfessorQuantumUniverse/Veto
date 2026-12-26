// data/repository/PrefsRepository.kt
package com.quantum_prof.vtscansuite.data.repository

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quantum_prof.vtscansuite.data.security.ApiKeyCipher
import com.quantum_prof.vtscansuite.ui.wording.Wording
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "settings")

internal val colorNoticePending = booleanPreferencesKey("color_notice_pending")

internal fun decideColorNotice(preferences: MutablePreferences) {
    if (preferences[colorNoticePending] == null) {
        preferences[colorNoticePending] = preferences.asMap().isNotEmpty()
    }
}

@Singleton
class PrefsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cipher: ApiKeyCipher
) {
    /** Alter Klartext-Schlüssel – wird nur noch gelesen, um einmalig zu migrieren. */
    private val legacyApiKey = stringPreferencesKey("api_key")

    /** Keystore-verschlüsselter API-Key (Base64). */
    private val encryptedApiKey = stringPreferencesKey("api_key_enc")

    private val showHelp = booleanPreferencesKey("show_help_icons")

    private val askBeforeUpload = booleanPreferencesKey("ask_before_upload")

    private val showSystemApps = booleanPreferencesKey("show_system_apps")

    private val hideWebApks = booleanPreferencesKey("hide_web_apks")

    private val showCommunity = booleanPreferencesKey("show_community")

    private val wallpaperColors = booleanPreferencesKey("use_wallpaper_colors")

    private val wording = stringPreferencesKey("wording")

    private val ringHintSeen = booleanPreferencesKey("ring_hint_seen")


    /**
     * Liefert den API-Key im Klartext (nur im Speicher). Solange [migrateLegacyKey] noch
     * nicht gelaufen ist, wird ersatzweise der alte Klartext-Wert gelesen, damit ein
     * Update niemals den Key des Nutzers verliert.
     */
    val apiKeyFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[encryptedApiKey]?.let { cipher.decrypt(it) } ?: preferences[legacyApiKey]
    }

    /** Ob auf der Ergebnisseite die Hilfe-Icons angezeigt werden (Default: an). */
    val showHelpFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[showHelp] ?: true
    }

    /**
     * Ob vor jedem Upload einer unbekannten Datei zurückgefragt wird (Default: an).
     *
     * Aus heißt: eine Datei, die VirusTotal nachweislich nicht kennt, wird direkt
     * hochgeladen. Die Einstellung liegt im "settings"-DataStore und ist damit aus Backups
     * und der Geräteübertragung ausgenommen – auf einem neuen Gerät wird also wieder gefragt.
     */
    val askBeforeUploadFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[askBeforeUpload] ?: true
    }

    /**
     * Ob System- und vorinstallierte Apps in der App-Liste auftauchen (Default: aus).
     * Sie sind nur zum Ansehen: am Sammelcheck nehmen sie nie teil.
     */
    val showSystemAppsFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[showSystemApps] ?: false
    }

    suspend fun setShowSystemApps(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[showSystemApps] = enabled
        }
    }

    /**
     * Ob Chromes Webseiten-Verknüpfungen (WebAPKs) aus der App-Liste fliegen (Default: ja).
     * Es sind keine echten Apps, VirusTotal kennt sie nicht, und sie verstopfen die Liste.
     */
    val hideWebApksFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[hideWebApks] ?: true
    }

    suspend fun setHideWebApks(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[hideWebApks] = enabled
        }
    }

    /**
     * Ob Berichte Community-Stimmen und den Knopf zum Laden der Kommentare zeigen
     * (Default: an). Die Kommentare selbst lädt erst der Knopf, weil das eine eigene Anfrage ist.
     */
    val showCommunityFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[showCommunity] ?: true
    }

    suspend fun setShowCommunity(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[showCommunity] = enabled
        }
    }

    /** Material You statt der eigenen Indigo-Palette (Default: aus, wirkt ab Android 12). */
    val wallpaperColorsFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[wallpaperColors] ?: false
    }

    /** Wie Ergebnisse benannt werden (Default: Vetos eigene Sprache). */
    val wordingFlow: Flow<Wording> = context.dataStore.data.map { preferences ->
        Wording.entries.find { it.name == preferences[wording] } ?: Wording.VETO
    }

    suspend fun setWording(value: Wording) {
        context.dataStore.edit { preferences -> preferences[wording] = value.name }
    }

    /** Ob der Hinweis auf das Abtasten des Rings schon einmal zu sehen war. */
    val ringHintSeenFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[ringHintSeen] ?: false
    }

    suspend fun markRingHintSeen() {
        context.dataStore.edit { preferences -> preferences[ringHintSeen] = true }
    }

    /** Ob der einmalige Hinweis auf die neuen Farben noch aussteht. */
    val colorNoticePendingFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[colorNoticePending] ?: false
    }

    /** Wer die Farben selbst wählt, kennt den Schalter: Der Hinweis ist damit erledigt. */
    suspend fun setWallpaperColors(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[wallpaperColors] = enabled
            preferences[colorNoticePending] = false
        }
    }

    suspend fun dismissColorNotice() {
        context.dataStore.edit { preferences ->
            preferences[colorNoticePending] = false
        }
    }

    /**
     * Entscheidet beim ersten Start ab 4.0, ob der Farbhinweis nötig ist: nur, wenn aus einer
     * älteren Version schon Einstellungen da sind. Neue Nutzer kennen es nicht anders.
     */
    suspend fun prepareColorNotice() {
        context.dataStore.edit { preferences -> decideColorNotice(preferences) }
    }

    suspend fun setAskBeforeUpload(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[askBeforeUpload] = enabled
        }
    }

    suspend fun saveApiKey(key: String) {
        val trimmed = key.trim()
        val encrypted = cipher.encrypt(trimmed)
        context.dataStore.edit { preferences ->
            preferences.remove(legacyApiKey)
            if (encrypted != null) {
                preferences[encryptedApiKey] = encrypted
            } else {
                // Keystore nicht verfügbar: lieber nichts persistieren als im Klartext.
                preferences.remove(encryptedApiKey)
            }
        }
    }

    suspend fun clearApiKey() {
        context.dataStore.edit { preferences ->
            preferences.remove(legacyApiKey)
            preferences.remove(encryptedApiKey)
        }
    }

    suspend fun setShowHelp(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[showHelp] = enabled
        }
    }

    /**
     * Überführt einen noch im Klartext gespeicherten Key (Versionen <= 2.2) in die
     * verschlüsselte Form und entfernt das Klartext-Feld. Wird einmalig beim App-Start
     * aufgerufen; danach ist im DataStore nur noch der Chiffretext enthalten.
     */
    suspend fun migrateLegacyKey() {
        val plain = context.dataStore.data.first()[legacyApiKey] ?: return
        val encrypted = cipher.encrypt(plain)
        context.dataStore.edit { preferences ->
            // Ein bereits verschlüsselt gespeicherter Wert hat Vorrang.
            if (encrypted != null && preferences[encryptedApiKey] == null) {
                preferences[encryptedApiKey] = encrypted
            }
            // Klartext verschwindet in jedem Fall – auch wenn kein Keystore verfügbar ist.
            preferences.remove(legacyApiKey)
        }
    }
}
