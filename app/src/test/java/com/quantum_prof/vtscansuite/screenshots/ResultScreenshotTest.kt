package com.quantum_prof.vtscansuite.screenshots

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.quantum_prof.vtscansuite.DemoReports
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.ui.results.ResultsScreen
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

class ResultScreenshotTest : ScreenshotTest() {

    private fun showReport(report: FileReportResponse, dark: Boolean = false) = show(dark) {
        ResultsScreen(report = report, isSaved = false, onToggleSave = {}, onBackClick = {})
    }

    private fun result(key: String, dark: Boolean, suffix: String) {
        showReport(DemoReports.all.getValue(key), dark)
        capture("result-$key-$suffix")
    }

    @Test fun clean_light() = result("0-vetoes", false, "light")
    @Test fun clean_dark() = result("0-vetoes", true, "dark")
    @Test fun one_light() = result("1-veto", false, "light")
    @Test fun one_dark() = result("1-veto", true, "dark")
    @Test fun three_light() = result("3-vetoes", false, "light")
    @Test fun three_dark() = result("3-vetoes", true, "dark")
    @Test fun forty_light() = result("40-vetoes", false, "light")
    @Test fun forty_dark() = result("40-vetoes", true, "dark")
    @Test fun doubts_light() = result("only-doubts", false, "light")
    @Test fun doubts_dark() = result("only-doubts", true, "dark")
    @Test fun abstentions_light() = result("many-abstentions", false, "light")
    @Test fun abstentions_dark() = result("many-abstentions", true, "dark")
    @Test fun unknown_light() = result("unknown", false, "light")
    @Test fun unknown_dark() = result("unknown", true, "dark")

    @Test @Config(qualifiers = SMALL_PHONE)
    fun three_small() = result("3-vetoes", false, "small")

    @Test @Config(qualifiers = SMALL_PHONE)
    fun unknown_small_largeText() {
        RuntimeEnvironment.setFontScale(2f)
        result("unknown", true, "small-large-text")
    }

    @Test
    fun forty_largeText() {
        RuntimeEnvironment.setFontScale(2f)
        result("40-vetoes", false, "large-text")
    }

    @Test
    fun clean_largeText() {
        RuntimeEnvironment.setFontScale(2f)
        result("0-vetoes", true, "large-text")
    }

    // ---- Verhalten ----

    @Test
    fun ring_isReadAsOneSentence() {
        showReport(DemoReports.report(vetoes = 3, abstained = 5))
        compose.onNodeWithContentDescription("67 engines, 3 vetoes, 5 abstained.").assertExists()
        // Die Antwort in der Mitte wird nicht zusätzlich vorgelesen, nur die Legende.
        compose.onAllNodesWithText("vetoes").assertCountEquals(1)
    }

    @Test
    fun ring_readsSingleVetoAndDoubts() {
        showReport(DemoReports.report(vetoes = 1, doubts = 2))
        compose.onNodeWithContentDescription("72 engines, 1 veto, 2 suspicious.").assertExists()
    }

    @Test
    fun ring_readsUnknown() {
        showReport(DemoReports.unknown)
        compose.onNodeWithContentDescription("No votes yet.").assertExists()
    }

    @Test
    fun result_neverPromisesSafety() {
        showReport(DemoReports.clean)
        listOf("100%", "safe").forEach {
            compose.onNode(hasText(it, substring = true, ignoreCase = true)).assertDoesNotExist()
        }
    }
}
