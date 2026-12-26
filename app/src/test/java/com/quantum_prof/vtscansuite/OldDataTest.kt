package com.quantum_prof.vtscansuite

import android.app.Application
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.quantum_prof.vtscansuite.data.model.AppScanOutcome
import com.quantum_prof.vtscansuite.data.model.savedScanFrom
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.data.repository.AppScanCacheRepository
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import com.quantum_prof.vtscansuite.data.repository.SavedScansRepository
import com.quantum_prof.vtscansuite.data.security.ApiKeyCipher
import com.quantum_prof.vtscansuite.di.NetworkModule
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
import com.quantum_prof.vtscansuite.ui.dashboard.ballotsOf
import com.quantum_prof.vtscansuite.ui.wording.Wording
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneOffset

/** Was Version 3.1 auf dem Gerät hinterlassen hat, im damaligen Format von Hand hingeschrieben. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class OldDataTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val json = NetworkModule.provideJson()
    private val scansJson = stringPreferencesKey("scans_json")

    private val file = """{"id":"f1","isUrl":false,"label":"Demo.apk","savedAt":1750000000000,"report":{"data":{"id":"f1",
        "type":"file","attributes":{"last_analysis_stats":{"harmless":1,"malicious":1,"suspicious":0,"undetected":2,
        "type-unsupported":1},"last_analysis_results":{"A":{"category":"malicious","engine_name":"A","result":"x"},
        "B":{"category":"harmless","engine_name":"B","result":null}},"size":5,"sha256":"f1","something_new":{"a":[1]}}}}}"""
    private val link = """{"id":"u1","isUrl":true,"label":"https://example.com/","savedAt":1750000000001,"report":{"data":
        {"id":"u1","type":"url","attributes":{"url":"https://example.com/","last_analysis_stats":{"harmless":60}}}}}"""

    private fun saved() = app.store("SavedScansRepository", "getSavedScansStore")

    @Test
    fun savedScans_openAsBefore_andNothingInThemIsLost() = runBlocking {
        saved().edit { it[scansJson] = "[$file,$link]" }
        val repository = SavedScansRepository(app, json)
        val scans = repository.savedScans.first()
        assertEquals(listOf("Demo.apk", "https://example.com/"), scans.map { it.label })
        assertEquals(listOf(false, true), scans.map { it.isUrl })
        val votes = scans[0].report.data.attributes.let { ballotsOf(it.lastAnalysisResults.values, it.lastAnalysisStats) }
        assertEquals(1, votes.count { it.vote == Vote.VETO })

        repository.restore(scans[0].copy(id = "again"), 0)
        assertTrue("something_new" in saved().data.first()[scansJson]!!)
        assertEquals(scans, repository.savedScans.first().drop(1))
    }

    @Test
    fun oneBrokenEntry_costsNothingElse_andIsKept() = runBlocking {
        saved().edit { it[scansJson] = """[$file,{"id":"broken","savedAt":"?"},$link]""" }
        val repository = SavedScansRepository(app, json)
        assertEquals(listOf("f1", "u1"), repository.savedScans.first().map { it.id })
        repository.remove("f1")
        assertEquals(listOf("u1"), repository.savedScans.first().map { it.id })
        assertTrue("broken" in saved().data.first()[stringPreferencesKey("scans_unreadable")]!!)
    }

    @Test
    fun unreadableList_isKeptBeforeAnythingNewIsWritten() = runBlocking {
        saved().edit { it[scansJson] = "[$file" }
        val repository = SavedScansRepository(app, json)
        assertTrue(repository.savedScans.first().isEmpty())
        assertEquals(-1, repository.remove("f1"))
        assertEquals("[$file", saved().data.first()[scansJson])
        repository.toggle(savedScanFrom(DemoReports.clean))
        assertEquals(1, repository.savedScans.first().size)
        assertTrue("[$file" in saved().data.first()[stringPreferencesKey("scans_unreadable")]!!)
    }

    @Test
    fun appResults_keepTheirVerdict_andShowARing() = runBlocking {
        app.store("AppScanCacheRepository", "getAppScansStore").edit {
            it[stringPreferencesKey("records_json")] =
                """[{"packageName":"demo.a","sha256":"a","versionCode":7,"apkSize":9,"checkedAt":1750000000000,
                "outcome":"KNOWN","malicious":2,"suspicious":1,"total":65},
                {"packageName":"demo.b","sha256":"b","versionCode":1,"apkSize":2,"checkedAt":1750000000000,"outcome":"UNKNOWN"},
                {"packageName":"demo.c","sha256":"c","versionCode":1,"apkSize":2,"checkedAt":1750000000000,"outcome":"LATER"}]"""
        }
        val records = AppScanCacheRepository(app, json).records.first()
        assertEquals(setOf("demo.a", "demo.b"), records.keys)
        val a = records.getValue("demo.a")
        assertTrue(a.matches(versionCode = 7, apkSize = 9))
        assertNull(a.votes)
        val ring = ballotsOf(a)
        assertEquals(65, ring.size)
        assertEquals(2, ring.count { it.vote == Vote.VETO })
        assertEquals(AppScanOutcome.UNKNOWN, records.getValue("demo.b").outcome)
    }

    @Test
    fun settings_staySet_andNewOnesHaveTheirDefault() = runBlocking {
        app.store("PrefsRepository", "getDataStore").edit {
            it.clear()
            it[booleanPreferencesKey("show_help_icons")] = false
            it[booleanPreferencesKey("ask_before_upload")] = false
            it[booleanPreferencesKey("show_system_apps")] = true
            it[booleanPreferencesKey("hide_web_apks")] = false
            it[booleanPreferencesKey("show_community")] = false
        }
        val prefs = PrefsRepository(app, ApiKeyCipher())
        prefs.prepareColorNotice()
        assertFalse(prefs.showHelpFlow.first())
        assertFalse(prefs.askBeforeUploadFlow.first())
        assertTrue(prefs.showSystemAppsFlow.first())
        assertFalse(prefs.hideWebApksFlow.first())
        assertFalse(prefs.showCommunityFlow.first())
        assertEquals(Wording.VETO, prefs.wordingFlow.first())
        assertFalse(prefs.wallpaperColorsFlow.first())
        assertTrue(prefs.colorNoticePendingFlow.first())
    }

    @Test
    fun todaysRequests_areStillCounted() = runBlocking {
        val budget = ApiBudgetRepository(app)
        app.store("ApiBudgetRepository", "getBudgetStore").edit {
            it[stringPreferencesKey("day_utc")] = LocalDate.now(ZoneOffset.UTC).toString()
            it[intPreferencesKey("used_today")] = 42
            it[intPreferencesKey("daily_limit")] = 1000
        }
        assertEquals(42, budget.usedToday.first())
        assertEquals(1000, budget.dailyLimit.first())
    }
}
