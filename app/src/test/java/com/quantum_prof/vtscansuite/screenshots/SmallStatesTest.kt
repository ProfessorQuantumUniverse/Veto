package com.quantum_prof.vtscansuite.screenshots

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.quantum_prof.vtscansuite.DemoReports
import com.quantum_prof.vtscansuite.data.model.savedScanFrom
import com.quantum_prof.vtscansuite.data.repository.SavedScansRepository
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.dashboard.BulkRunningPill
import com.quantum_prof.vtscansuite.ui.dashboard.SavedScansScreen
import com.quantum_prof.vtscansuite.ui.dashboard.progressSeats
import com.quantum_prof.vtscansuite.ui.results.ResultsScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Speichern, Löschen mit „Undo“ und der Stand des Sammellaufs. */
class SmallStatesTest : ScreenshotTest() {
    private val scans = DemoReports.all.values.mapIndexed { i, report ->
        savedScanFrom(report, savedAt = 1_750_000_000_000 + i, labelOverride = "sample $i").copy(id = "$i", isUrl = i % 2 == 1)
    }

    @Test
    fun undo_bringsBackTheWholeReport_whereItWas() = runBlocking {
        val repository = SavedScansRepository(ApplicationProvider.getApplicationContext<Application>(), Json)
        repository.savedScans.first().forEach { repository.remove(it.id) }
        scans.reversed().forEach { repository.upsert(it) }
        val before = repository.savedScans.first()
        assertEquals(scans.map { it.label }, before.map { it.label })
        for (i in listOf(0, 3, scans.lastIndex)) {
            assertEquals(i, repository.remove("$i"))
            assertEquals(scans.size - 1, repository.savedScans.first().size)
            repository.restore(before[i], i)
            assertEquals(before, repository.savedScans.first())
        }
        assertEquals(-1, repository.remove("nothing"))
        // Zweimal zurückholen verdoppelt nichts, und Neueres wird nicht überschrieben.
        repository.restore(scans[0].copy(label = "older"), 0)
        assertEquals(before, repository.savedScans.first())
        // Schnelles Doppeltippen auf das Lesezeichen: hin und wieder zurück.
        repository.toggle(scans[2].copy(id = "new"))
        assertEquals("new", repository.savedScans.first().first().id)
        repository.toggle(scans[2].copy(id = "new"))
        assertEquals(before, repository.savedScans.first())
    }

    @Test
    fun delete_opensTheRing_andHappensOnce() {
        val deleted = mutableListOf<String>()
        compose.mainClock.autoAdvance = false
        show { SavedScansScreen(scans, apiKeySaved = true, onOpenSavedScan = {}, onDeleteSavedScan = { deleted += it.id }) }
        compose.mainClock.advanceTimeBy(1_000)
        val button = compose.onAllNodesWithContentDescription("Delete", substring = true).onFirst()
        button.performClick()
        button.performClick()
        compose.mainClock.advanceTimeBy(90)
        capture("saved-deleting")
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(listOf("0"), deleted)
    }

    @Test
    fun save_makesOneSegmentJump() {
        compose.mainClock.autoAdvance = false
        var isSaved by mutableStateOf(false)
        show { ResultsScreen(DemoReports.clean, isSaved = isSaved, onToggleSave = { isSaved = !isSaved }, onBackClick = {}) }
        compose.mainClock.advanceTimeBy(4_000)
        compose.onNodeWithContentDescription("Save scan").performClick()
        compose.mainClock.advanceTimeBy(130)
        capture("result-saving")
        assertTrue(isSaved)
    }

    @Test
    fun bulkCheck_showsOneSegmentPerApp() {
        show {
            Box(Modifier.padding(16.dp)) {
                BulkRunningPill(BulkCheckState.Running(done = 7, total = 24, currentApp = "Demo App"), onCancel = {})
            }
        }
        capture("bulk-running")
    }

    @Test
    fun progress_neverRunsAhead() {
        fun filled(done: Int, total: Int) = progressSeats(done, total).count { it.vote == Vote.CLEAR }
        assertEquals(24, progressSeats(0, 24).size)
        assertEquals(0, filled(0, 24))
        assertEquals(7, filled(7, 24))
        assertEquals(36, progressSeats(1, 100).size)
        assertEquals(0, filled(1, 100))
        assertEquals(35, filled(99, 100))
        assertEquals(36, filled(100, 100))
        assertEquals(0, filled(0, 0))
        assertEquals(1, progressSeats(0, 0).size)
    }
}
