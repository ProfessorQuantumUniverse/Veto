package com.quantum_prof.vtscansuite.screenshots

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.quantum_prof.vtscansuite.DemoApps
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.ui.components.votering.RingTimeline
import com.quantum_prof.vtscansuite.ui.dashboard.AppFilter
import com.quantum_prof.vtscansuite.ui.dashboard.AppListState
import com.quantum_prof.vtscansuite.ui.dashboard.AppRingState
import com.quantum_prof.vtscansuite.ui.dashboard.HomeScreen
import com.quantum_prof.vtscansuite.ui.dashboard.InstalledAppsScreen
import com.quantum_prof.vtscansuite.ui.dashboard.appRingOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

class HomeScreenshotTest : ScreenshotTest() {

    private val some = DemoApps.apps(58).let {
        appRingOf(it, DemoApps.records(it, checked = 41, unknown = setOf(4, 17, 30), vetoes = setOf(12)))
    }
    private val opened = mutableListOf<AppFilter>()

    private fun home(
        ring: AppRingState?,
        dark: Boolean = false,
        apiKeySaved: Boolean = true,
        bulkCheck: BulkCheckState = BulkCheckState.Idle,
        notice: Boolean = false,
        time: Float = RingTimeline.END
    ) = show(dark) {
        HomeScreen(
            apiKeySaved = apiKeySaved, appRing = ring, clipboardUrl = null, savedCount = 3,
            onScanClipboard = {}, onNavigateTo = {}, onOpenApps = { opened += it },
            bulkCheck = bulkCheck, requestsUsedToday = 41, showColorNotice = notice, ringTime = { time }
        )
    }

    @Test fun some_light() { home(some); capture("home-some-checked-light") }
    @Test fun some_dark() { home(some, dark = true); capture("home-some-checked-dark") }

    @Test
    fun all_clear() {
        val apps = DemoApps.apps(34)
        home(appRingOf(apps, DemoApps.records(apps, 34)))
        capture("home-all-clear")
    }

    @Test
    fun none_checked() {
        home(appRingOf(DemoApps.apps(58), emptyMap()), dark = true)
        capture("home-none-checked")
    }

    @Test
    fun many_apps_checking() {
        val apps = DemoApps.apps(190)
        val ring = appRingOf(apps, DemoApps.records(apps, 120, unknown = (0..60 step 6).toSet(), vetoes = setOf(100)))
        home(ring, dark = true, bulkCheck = BulkCheckState.Running(12, 82, "Demo"))
        capture("home-many-apps-checking")
    }

    @Test fun loading() { home(null); capture("home-loading") }
    @Test fun no_apps() { home(appRingOf(emptyList(), emptyMap())); capture("home-no-apps") }
    @Test fun no_key_light() { home(null, apiKeySaved = false); capture("home-no-key-light") }
    @Test fun no_key_dark() { home(null, dark = true, apiKeySaved = false); capture("home-no-key-dark") }
    @Test fun notice() { home(some, notice = true); capture("home-color-notice") }
    @Test fun assembling() { home(some, dark = true, time = 620f); capture("home-assembling") }

    @Test
    fun app_list() {
        val apps = DemoApps.apps(58)
        val records = DemoApps.records(apps, checked = 41, unknown = setOf(4, 17, 30), vetoes = setOf(12))
        show(dark = true) {
            InstalledAppsScreen(
                appList = AppListState.Ready(apps), apiKeySaved = true, onAppSelected = {},
                records = records, ring = appRingOf(apps, records), requestsUsedToday = 41
            )
        }
        capture("app-list")
    }

    @Test @Config(qualifiers = SMALL_PHONE)
    fun small_largeText() {
        RuntimeEnvironment.setFontScale(2f)
        home(some)
        capture("home-small-large-text")
    }

    @Test
    fun ring_opensVetoesFirst_butTheTileShowsAll() {
        home(some)
        compose.onNodeWithText("3 unknown · 1 with vetoes").assertIsDisplayed().performClick()
        compose.onNodeWithText("Apps").performClick()
        assertEquals(listOf(AppFilter.VETOES, AppFilter.ALL), opened)
    }

    @Test
    fun ring_saysThatASegmentIsAnApp() {
        home(some)
        compose.onNodeWithText("Each segment is one of your 58 apps.").assertIsDisplayed()
    }
}
