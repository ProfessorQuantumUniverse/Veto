package com.quantum_prof.vtscansuite.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.DemoApps
import com.quantum_prof.vtscansuite.DemoReports
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.model.savedScanFrom
import com.quantum_prof.vtscansuite.ui.components.votering.toTally
import com.quantum_prof.vtscansuite.ui.dashboard.AppFilter
import com.quantum_prof.vtscansuite.ui.dashboard.AppListState
import com.quantum_prof.vtscansuite.ui.dashboard.HomeScreen
import com.quantum_prof.vtscansuite.ui.dashboard.InstalledAppsScreen
import com.quantum_prof.vtscansuite.ui.dashboard.SavedScansScreen
import com.quantum_prof.vtscansuite.ui.dashboard.ScanWindow
import com.quantum_prof.vtscansuite.ui.dashboard.SettingsScreen
import com.quantum_prof.vtscansuite.ui.dashboard.appRingOf
import com.quantum_prof.vtscansuite.ui.results.ResultsScreen
import com.quantum_prof.vtscansuite.share.shareText
import com.quantum_prof.vtscansuite.ui.wording.Wording
import com.quantum_prof.vtscansuite.ui.wording.Words
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** „Veto“ allein ist der Name der App, alles andere ein Urteil. */
private val vetoWord = Regex("(?i:vetoes)|\\bveto\\b|(?i:(no|one|a|\\d+) veto\\b)")
private val promise = Regex("(?i)\\bsafe\\b|\\bclean\\b|100 ?%")

/** Im Detection-Modus ist nirgends von Vetos die Rede, und keine Sprache verspricht Sicherheit. */
class WordingTest : ScreenshotTest() {

    private val res get() = RuntimeEnvironment.getApplication().resources

    private fun assertPlain(where: String, text: String) {
        assertTrue("$where: $text", vetoWord.find(text) == null)
        assertTrue("$where: $text", promise.find(text) == null)
    }

    private fun textsOf(node: SemanticsNode): List<String> = buildList {
        val c = node.config
        c.getOrNull(SemanticsProperties.Text)?.forEach { add(it.text) }
        c.getOrNull(SemanticsProperties.ContentDescription)?.let(::addAll)
        c.getOrNull(SemanticsProperties.StateDescription)?.let(::add)
        c.getOrNull(SemanticsProperties.PaneTitle)?.let(::add)
        node.children.forEach { addAll(textsOf(it)) }
    }

    private fun assertScreenIsPlain(where: String) {
        val texts = textsOf(compose.onRoot(useUnmergedTree = true).fetchSemanticsNode())
        assertTrue(where, texts.size > 2)
        texts.forEach { assertPlain(where, it) }
    }

    /** Die Liste in Schritten durchgehen: Was nicht zu sehen ist, gibt es im Baum noch nicht. */
    private fun assertListIsPlain(where: String, items: Int) {
        assertScreenIsPlain(where)
        for (i in 3 until items step 3) {
            compose.onNode(hasScrollToNodeAction()).performScrollToIndex(i)
            assertScreenIsPlain("$where, $i")
        }
    }

    private fun plain(content: @Composable () -> Unit) = show(wording = Wording.DETECTION, content = content)

    @Test
    fun everyText_existsInBothVersions() {
        val names = (R.string::class.java.fields + R.plurals::class.java.fields).map { it.name }
        fun of(prefix: String) = names.filter { it.startsWith(prefix) }.map { it.removePrefix(prefix) }.toSet()
        // Diese Sätze ordnet nur eine der beiden Sprachen so ein; die andere nennt dafür Zahlen.
        assertEquals(setOf("no_objection_of", "do_not_open", "text_suspicious"), of("veto_") - of("detection_"))
        assertEquals(setOf("malicious_of", "suspicious_of"), of("detection_") - of("veto_"))
    }

    @Test
    fun plainTexts_neverSayVeto() {
        R.string::class.java.fields.filter { it.name.startsWith("detection_") }
            .forEach { assertPlain(it.name, res.getString(it.getInt(null))) }
        R.plurals::class.java.fields.filter { it.name.startsWith("detection_") }.forEach { field ->
            listOf(1, 3).forEach { assertPlain(field.name, res.getQuantityString(field.getInt(null), it, it)) }
        }
    }

    @Test
    fun vetoTexts_neverPromiseSafety() {
        R.string::class.java.fields.filter { it.name.startsWith("veto_") }
            .forEach { assertTrue(it.name, promise.find(res.getString(it.getInt(null))) == null) }
    }

    @Test
    fun notificationsAndSharedText_arePlain() {
        val words = Words(res, Wording.DETECTION)
        DemoReports.all.forEach { (name, report) ->
            val verdict = words.verdict(report.data.attributes.lastAnalysisStats.toTally())
            assertPlain(name, "${verdict.title} ${verdict.headline} ${verdict.detail}")
            assertPlain(name, shareText(report, words))
        }
        assertEquals("Rate limit reached", words.limitTitle)
        assertTrue("Result: 3 detections. 3 of 67 engines flagged this as malicious." in shareText(DemoReports.threeVetoes, words))
        assertTrue("Result: 3 vetoes. Best not to open this." in shareText(DemoReports.threeVetoes, Words(res, Wording.VETO)))
    }

    private fun report(key: String) {
        plain { ResultsScreen(DemoReports.all.getValue(key), isSaved = false, onToggleSave = {}, onBackClick = {}) }
        capture("result-$key-detection")
        assertListIsPlain(key, items = 5)
    }

    @Test fun report_0() = report("0-vetoes")
    @Test fun report_1() = report("1-veto")
    @Test fun report_3() = report("3-vetoes")
    @Test fun report_40() = report("40-vetoes")
    @Test fun report_doubts() = report("only-doubts")
    @Test fun report_unknown() = report("unknown")

    @Test
    fun report_detailed_app() = detailed(DemoReports.fullApp)

    @Test
    fun report_detailed_link() = detailed(DemoReports.link)

    private fun detailed(report: FileReportResponse) {
        plain { ResultsScreen(report, isSaved = false, onToggleSave = {}, onBackClick = {}) }
        compose.onNodeWithText("Detailed").performClick()
        assertListIsPlain("detailed", items = 12)
    }

    @Test
    fun home() {
        val apps = DemoApps.apps(58)
        plain {
            HomeScreen(
                apiKeySaved = true,
                appRing = appRingOf(apps, DemoApps.mixed(apps)),
                clipboardUrl = null, savedCount = 3, onScanClipboard = {}, onNavigateTo = {}, onOpenApps = {}
            )
        }
        capture("home-detection")
        assertScreenIsPlain("home")
    }

    private fun apps(filter: AppFilter, wording: Wording, empty: Boolean = false) {
        val apps = DemoApps.apps(58)
        val records = if (empty) emptyMap() else DemoApps.mixed(apps)
        show(dark = wording == Wording.DETECTION, wording = wording) {
            InstalledAppsScreen(
                appList = AppListState.Ready(apps), apiKeySaved = true, onAppSelected = {},
                records = records, ring = appRingOf(apps, records), requestsUsedToday = 41, initialFilter = filter
            )
        }
        val name = filter.name.lowercase()
        capture("apps-$name-${if (empty) "empty-" else ""}${wording.name.lowercase()}")
        if (wording == Wording.DETECTION) assertScreenIsPlain(name)
    }

    @Test fun apps_all() = apps(AppFilter.ALL, Wording.VETO)
    @Test fun apps_vetoes() = apps(AppFilter.VETOES, Wording.VETO)
    @Test fun apps_doubts() = apps(AppFilter.DOUBTS, Wording.VETO)
    @Test fun apps_clear() = apps(AppFilter.CLEAR, Wording.VETO)
    @Test fun apps_unknown() = apps(AppFilter.UNKNOWN, Wording.VETO)
    @Test fun apps_unchecked() = apps(AppFilter.UNCHECKED, Wording.VETO)
    @Test fun apps_all_plain() = apps(AppFilter.ALL, Wording.DETECTION)
    @Test fun apps_vetoes_plain() = apps(AppFilter.VETOES, Wording.DETECTION)
    @Test fun apps_doubts_plain() = apps(AppFilter.DOUBTS, Wording.DETECTION)
    @Test fun apps_clear_plain() = apps(AppFilter.CLEAR, Wording.DETECTION)
    @Test fun apps_empty_vetoes() = apps(AppFilter.VETOES, Wording.DETECTION, empty = true)
    @Test fun apps_empty_doubts() = apps(AppFilter.DOUBTS, Wording.DETECTION, empty = true)
    @Test fun apps_empty_clear() = apps(AppFilter.CLEAR, Wording.VETO, empty = true)

    @Test @Config(qualifiers = SMALL_PHONE)
    fun apps_small_largeText() {
        RuntimeEnvironment.setFontScale(1.6f)
        val apps = DemoApps.apps(58)
        val records = DemoApps.mixed(apps)
        show(wording = Wording.DETECTION) {
            InstalledAppsScreen(
                appList = AppListState.Ready(apps), apiKeySaved = true, onAppSelected = {},
                records = records, ring = appRingOf(apps, records)
            )
        }
        capture("apps-small-large-text")
    }

    private fun saved(wording: Wording, empty: Boolean = false) {
        val scans = if (empty) emptyList() else DemoReports.all.map { (name, report) ->
            savedScanFrom(report, savedAt = 1_750_000_000_000, labelOverride = name.replace("veto", "sample")).copy(id = name)
        }
        show(wording = wording) { SavedScansScreen(scans, apiKeySaved = true, onOpenSavedScan = {}, onDeleteSavedScan = {}) }
        capture("saved-${if (empty) "empty-" else ""}${wording.name.lowercase()}")
        if (wording == Wording.DETECTION) assertScreenIsPlain("saved")
    }

    @Test fun saved_veto() = saved(Wording.VETO)
    @Test fun saved_plain() = saved(Wording.DETECTION)
    @Test fun saved_empty() = saved(Wording.VETO, empty = true)
    @Test fun saved_empty_plain() = saved(Wording.DETECTION, empty = true)

    private fun window(key: String) {
        compose.mainClock.autoAdvance = false
        plain { ScanWindow(scanStates.getValue(key), false, {}, {}, {}, {}, {}, {}, fixedNow = NOW) }
        compose.mainClock.advanceTimeBy(1_000)
        assertScreenIsPlain(key)
    }

    @Test fun window_checking() = window("checking")
    @Test fun window_uploading() = window("uploading")
    @Test fun window_analyzing() = window("analyzing")
    @Test fun window_fetching() = window("fetching")
    @Test fun window_question() = window("question")
    @Test fun window_limit() = window("limit")
    @Test fun window_limit_day() = window("limit-day")
    @Test fun window_error() = window("error")
    @Test fun window_cancelled() = window("cancelled")

    @Test
    fun setting_offersBoth() {
        val chosen = mutableListOf<Wording>()
        show {
            SettingsScreen(
                apiKeySaved = true, onSaveApiKey = {}, showHelp = true, onSetShowHelp = {}, onSetWording = { chosen += it }
            )
        }
        compose.onNodeWithText("Detection").performScrollTo()
        capture("settings-wording")
        compose.onNodeWithText("Detection").performClick()
        assertEquals(listOf(Wording.DETECTION), chosen)
    }
}
