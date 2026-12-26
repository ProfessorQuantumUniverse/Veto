package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.AppScanOutcome
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsFrom
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
import com.quantum_prof.vtscansuite.ui.components.votering.lettersOf
import com.quantum_prof.vtscansuite.ui.components.votering.tallyOf
import com.quantum_prof.vtscansuite.ui.dashboard.AppFilter
import com.quantum_prof.vtscansuite.ui.dashboard.ballotsOf
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppFilterTest {
    private val app = DemoApps.apps(1).single()

    /** Alles, was ein Eintrag sein kann, jeweils mit dem Filter, in den er gehört. */
    private val cases: List<Pair<AppScanRecord?, AppFilter>> = listOf(
        null to AppFilter.UNCHECKED,
        DemoApps.record(app, outcome = AppScanOutcome.UNKNOWN, total = 0) to AppFilter.UNKNOWN,
        DemoApps.record(app, total = 0) to AppFilter.UNKNOWN,
        DemoApps.record(app) to AppFilter.CLEAR,
        DemoApps.record(app, suspicious = 2) to AppFilter.DOUBTS,
        DemoApps.record(app, malicious = 1) to AppFilter.VETOES,
        DemoApps.record(app, malicious = 1, suspicious = 5) to AppFilter.VETOES
    )

    @Test
    fun `every app is in exactly one filter besides all`() {
        cases.forEach { (record, expected) ->
            assertEquals("$record", listOf(AppFilter.ALL, expected), AppFilter.entries.filter { it.accepts(record) })
        }
        assertEquals(AppFilter.entries.toSet() - AppFilter.ALL, cases.map { it.second }.toSet())
    }

    @Test
    fun `a row ring shows the same votes as the report`() {
        DemoReports.all.values.forEach { report ->
            val attr = report.data.attributes
            val ring = ballotsOf(attr.lastAnalysisResults.values, attr.lastAnalysisStats)
            assertEquals(ring.map { it.vote }, ballotsFrom(lettersOf(ring))?.map { it.vote })
        }
        assertNull(ballotsFrom("CC?"))
    }

    @Test
    fun `records from before the ring only show their totals`() {
        val old = """{"packageName":"a","sha256":"h","versionCode":1,"apkSize":1,"checkedAt":0,"outcome":"KNOWN","malicious":2,"suspicious":1,"total":67}"""
        val tally = tallyOf(ballotsOf(Json.decodeFromString<AppScanRecord>(old)).map { it.vote })
        assertEquals(listOf(2, 1, 64, 0), listOf(tally.vetoes, tally.doubts, tally.clear, tally.abstained))
        assertEquals(setOf(Vote.OPEN), ballotsOf(null as AppScanRecord?).map { it.vote }.toSet())
    }
}
