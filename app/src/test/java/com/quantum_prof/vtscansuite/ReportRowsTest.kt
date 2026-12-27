package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.ui.results.FIRST_OBJECTIONS
import com.quantum_prof.vtscansuite.ui.results.ReportPart
import com.quantum_prof.vtscansuite.ui.results.ReportPart.*
import com.quantum_prof.vtscansuite.ui.results.ReportView
import com.quantum_prof.vtscansuite.ui.results.reportRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Die Reihenfolge des Berichts: die wichtigste Frage zuerst. */
class ReportRowsTest {
    private fun rows(report: FileReportResponse, view: ReportView = ReportView()) = reportRows(report.data.attributes, view)
    private fun parts(report: FileReportResponse, view: ReportView = ReportView()): List<ReportPart> =
        rows(report, view).filter { it.engine == null }.map { it.part }

    @Test
    fun `quick stays short and names the objections right below the verdict`() {
        assertEquals(listOf(MODE, VERDICT, VOTES, OTHERS, SUBJECT, COMMENTS, BROWSER), parts(DemoReports.clean))
        assertEquals(
            listOf(MODE, VERDICT, INSTALLED, OBJECTIONS, VOTES, OTHERS, SUBJECT, HISTORY, COMMENTS, BROWSER),
            parts(DemoReports.fullApp, ReportView(isInstalled = true))
        )
        // Drei Vetos, danach der eine Verdacht.
        assertEquals(
            listOf("malicious", "malicious", "malicious", "suspicious"),
            rows(DemoReports.threeVetoes).mapNotNull { it.engine?.category }
        )
    }

    @Test
    fun `many objections are cut until asked for`() {
        val short = rows(DemoReports.fortyVetoes)
        assertEquals(FIRST_OBJECTIONS, short.count { it.engine != null })
        assertTrue(short.any { it.part == SHOW_ALL })
        val all = rows(DemoReports.fortyVetoes, ReportView(allObjections = true))
        assertEquals(42, all.count { it.engine != null })
        assertTrue(all.none { it.part == SHOW_ALL })
    }

    @Test
    fun `opened up, every engine has exactly one row`() {
        (DemoReports.all.values + DemoReports.link).forEach { report ->
            val rows = rows(report, ReportView(isDetailed = true, allObjections = true, showOthers = true))
            assertEquals(
                report.data.attributes.lastAnalysisResults.keys.sorted(), rows.mapNotNull { it.engine?.engineName }.sorted()
            )
            assertEquals(rows.size, rows.map { it.key }.toSet().size)
        }
    }

    @Test
    fun `detailed adds the technical groups at the end and leaves the rest where it was`() {
        val view = ReportView(isDetailed = true, hasWebsite = true, hasExtra = true)
        assertEquals(
            listOf(MODE, VERDICT, OBJECTIONS, VOTES, OTHERS, THREAT, SUBJECT, HISTORY, COMMENTS, FILE, ANDROID, BEHAVIOR, FINGERPRINTS, EXTRA, BROWSER),
            parts(DemoReports.fullApp, view)
        )
        assertEquals(
            listOf(MODE, VERDICT, IMITATION, OBJECTIONS, VOTES, OTHERS, SUBJECT, HISTORY, COMMENTS, LINK, WEBSITE, EXTRA, BROWSER),
            parts(DemoReports.link, view)
        )
    }
}
