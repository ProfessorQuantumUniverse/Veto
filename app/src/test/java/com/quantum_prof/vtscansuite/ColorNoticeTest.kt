package com.quantum_prof.vtscansuite

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quantum_prof.vtscansuite.data.repository.colorNoticePending
import com.quantum_prof.vtscansuite.data.repository.decideColorNotice
import org.junit.Assert.assertEquals
import org.junit.Test

class ColorNoticeTest {

    @Test
    fun `an existing user gets the notice and keeps every setting`() {
        val prefs = mutablePreferencesOf(stringPreferencesKey("api_key_enc") to "cipher")
        decideColorNotice(prefs)
        assertEquals(true, prefs[colorNoticePending])
        assertEquals("cipher", prefs[stringPreferencesKey("api_key_enc")])
    }

    @Test
    fun `a new user never gets it, not even after saving settings`() {
        val prefs = mutablePreferencesOf()
        decideColorNotice(prefs)
        prefs[booleanPreferencesKey("show_help_icons")] = false
        decideColorNotice(prefs)
        assertEquals(false, prefs[colorNoticePending])
    }

    @Test
    fun `once answered it does not come back`() {
        val prefs = mutablePreferencesOf(
            stringPreferencesKey("api_key_enc") to "cipher",
            colorNoticePending to false
        )
        decideColorNotice(prefs)
        assertEquals(false, prefs[colorNoticePending])
    }
}
