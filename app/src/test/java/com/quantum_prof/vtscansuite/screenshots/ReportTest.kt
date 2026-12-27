package com.quantum_prof.vtscansuite.screenshots

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.quantum_prof.vtscansuite.DemoReports
import com.quantum_prof.vtscansuite.data.model.AnalysisStats
import com.quantum_prof.vtscansuite.data.model.DomainAttributes
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.PopularityRank
import com.quantum_prof.vtscansuite.data.model.Votes
import com.quantum_prof.vtscansuite.ui.results.DomainInfo
import com.quantum_prof.vtscansuite.ui.results.ResultsScreen
import com.quantum_prof.vtscansuite.ui.wording.Wording
import kotlinx.serialization.json.Json
import org.junit.Test
import org.robolectric.annotation.Config

/** Ganze Berichte auf einem sehr hohen Bildschirm: Reihenfolge, Abstände und Umbrüche. */
@Config(qualifiers = "w411dp-h2500dp-xhdpi")
class ReportTest : ScreenshotTest() {
    private val website = DomainInfo.Ready(
        "shop.example.com",
        // Weit genug zurück, damit sich „years ago“ nicht mit jedem Tag ändert.
        DomainAttributes(
            lastAnalysisStats = AnalysisStats(harmless = 60, undetected = 32), registrar = "Demo Registrar",
            popularityRanks = mapOf("Demo List" to PopularityRank(48_211)), totalVotes = Votes(6, 2),
            firstSeenDate = 1_500_000_000L,
            lastHttpsCertificate = Json.parseToJsonElement(
                """{"issuer": {"O": "Demo CA"}, "validity": {"not_before": "2026-01-02 08:00:00", "not_after": "2026-04-02 08:00:00"}}"""
            ),
            creationDate = System.currentTimeMillis() / 1000 - 12 * 86_400L
        )
    )

    private fun open(report: FileReportResponse, detailed: Boolean, dark: Boolean = false, wording: Wording = Wording.VETO) {
        show(dark, wording) {
            ResultsScreen(
                report, isSaved = false, onToggleSave = {}, onBackClick = {},
                domainInfo = website.takeIf { report.data.type == "url" }
            )
        }
        if (detailed) compose.onNodeWithText("Detailed").performClick()
    }

    @Test fun app_quick() { open(DemoReports.fullApp, detailed = false); capture("report-app-quick") }
    @Test fun app_detailed() { open(DemoReports.fullApp, detailed = true, dark = true); capture("report-app-detailed") }
    @Test fun app_detailed_plain() { open(DemoReports.fullApp, detailed = true, wording = Wording.DETECTION); capture("report-app-detailed-detection") }
    @Test fun many_quick() { open(DemoReports.fortyVetoes, detailed = false, dark = true); capture("report-40-vetoes-quick") }

    @Test
    fun link_quick() {
        show { ResultsScreen(DemoReports.link, isSaved = false, onToggleSave = {}, onBackClick = {}) }
        capture("report-link-quick")
    }

    // Ohne Aufnahme: Das Alter der Website ist jeden Tag ein anderes Datum.
    @Test
    fun link_tellsTheAgeOfTheWebsite() {
        open(DemoReports.link, detailed = false)
        compose.onNodeWithText("Seems to imitate Example Bank").assertExists()
        listOf("What was checked", "Leads to", "Website", "Registered").forEach { compose.onNodeWithText(it).assertExists() }
        compose.onNode(hasText("12 days ago", substring = true)).assertExists()
        compose.onNodeWithText("No vetoes (92 engines)").assertExists()
    }

    @Test
    fun link_details() {
        // Ohne Registrierungsdatum, damit das Bild jeden Tag gleich ist.
        show(dark = true) {
            ResultsScreen(
                DemoReports.link, isSaved = false, onToggleSave = {}, onBackClick = {},
                domainInfo = website.copy(attributes = website.attributes.copy(creationDate = null))
            )
        }
        compose.onNodeWithText("Detailed").performClick()
        listOf("More about the link", "More about the website").forEach {
            compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(it))
            compose.onNodeWithText(it).performClick()
            compose.waitForIdle()
        }
        capture("report-link-detailed")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("View full report on VirusTotal"))
        capture("report-website-detailed")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("More about the link"))
        compose.onNodeWithText("Trackers").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("DA-4711").assertExists()
    }

    @Test
    fun groups_areClosed_andNothingIsLost() {
        open(DemoReports.fullApp, detailed = true)
        compose.onNodeWithText("Format by its first bytes (Magic)").assertDoesNotExist()
        compose.onNodeWithText("More about the file").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Format by its first bytes (Magic)").assertExists()
        compose.onNodeWithText("Likely file types (TrID)").assertExists()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Inside the app"))
        compose.onNodeWithText("Inside the app").performClick()
        compose.waitForIdle()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Fingerprints and signature"))
        compose.onNodeWithText("Fingerprints and signature").performClick()
        compose.waitForIdle()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("View full report on VirusTotal"))
        compose.onAllNodesWithText("Permissions").assertCountEquals(2)
        capture("report-groups-open")
    }
}
