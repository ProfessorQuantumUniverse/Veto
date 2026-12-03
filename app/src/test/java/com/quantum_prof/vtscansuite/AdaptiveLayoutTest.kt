package com.quantum_prof.vtscansuite

import android.content.res.Configuration
import com.quantum_prof.vtscansuite.ui.adaptive.AdaptiveInfo
import com.quantum_prof.vtscansuite.ui.adaptive.WidthClass
import com.quantum_prof.vtscansuite.ui.adaptive.isTelevisionUiMode
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardSubScreen
import com.quantum_prof.vtscansuite.ui.dashboard.RailDestinations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Die Rechnung hinter der adaptiven Oberfläche: Fensterklassen, Navigationsleiste, Ränder und
 * die Auswahl in der Leiste. Das ersetzt keinen Test auf einem Gerät (Fokus, Darstellung),
 * hält aber die Grenzwerte fest.
 */
class AdaptiveLayoutTest {

    // ---- Fensterklassen ---------------------------------------------------------------------

    @Test
    fun `window width classes switch at 600 and 840 dp`() {
        assertEquals(WidthClass.COMPACT, WidthClass.fromDp(0))
        assertEquals(WidthClass.COMPACT, WidthClass.fromDp(599))
        assertEquals(WidthClass.MEDIUM, WidthClass.fromDp(600))
        assertEquals(WidthClass.MEDIUM, WidthClass.fromDp(839))
        assertEquals(WidthClass.EXPANDED, WidthClass.fromDp(840))
        assertEquals(WidthClass.EXPANDED, WidthClass.fromDp(2560))
    }

    // ---- Telefon: bleibt, wie es war --------------------------------------------------------------

    @Test
    fun `a phone keeps the existing layout`() {
        val phone = AdaptiveInfo(widthDp = 411, isTelevision = false)
        assertFalse(phone.useNavigationRail)
        assertEquals(1, phone.homeColumns)
        assertEquals(0, phone.railWidthDp)
        assertEquals(Int.MAX_VALUE, phone.contentMaxWidthDp)
        assertEquals(0, phone.contentSidePaddingDp)
        assertEquals(0, phone.safeAreaHorizontalDp)
        assertEquals(0, phone.safeAreaVerticalDp)
    }

    @Test
    fun `a tablet in a narrow split screen window behaves like a phone`() {
        val narrow = AdaptiveInfo(widthDp = 400, isTelevision = false)
        assertEquals(WidthClass.COMPACT, narrow.widthClass)
        assertFalse(narrow.useNavigationRail)
    }

    @Test
    fun `a phone in landscape stays compact below 600 dp but uses the rail from 600 dp`() {
        assertFalse(AdaptiveInfo(widthDp = 540, isTelevision = false).useNavigationRail)
        assertTrue(AdaptiveInfo(widthDp = 891, isTelevision = false).useNavigationRail)
    }

    // ---- Tablet ---------------------------------------------------------------------------------

    @Test
    fun `an expanded tablet gets the rail, two columns and a centered bounded content area`() {
        val tablet = AdaptiveInfo(widthDp = 1280, isTelevision = false)
        assertTrue(tablet.useNavigationRail)
        assertEquals(2, tablet.homeColumns)
        assertEquals(80, tablet.railWidthDp)
        assertEquals(840, tablet.contentMaxWidthDp)
        // (1280 - 80 - 840) / 2: gleiche Ränder links und rechts vom Inhalt neben der Leiste.
        assertEquals(180, tablet.contentSidePaddingDp)
    }

    @Test
    fun `a medium window never gets a negative side padding`() {
        val medium = AdaptiveInfo(widthDp = 700, isTelevision = false)
        assertEquals(WidthClass.MEDIUM, medium.widthClass)
        assertEquals(720, medium.contentMaxWidthDp)
        assertEquals(0, medium.contentSidePaddingDp)
    }

    @Test
    fun `content plus rail never exceeds the window width`() {
        for (width in listOf(600, 700, 840, 960, 1024, 1280, 1600, 2560)) {
            val info = AdaptiveInfo(widthDp = width, isTelevision = false)
            val used = info.railWidthDp + 2 * info.contentSidePaddingDp +
                minOf(info.contentMaxWidthDp, width - info.railWidthDp)
            assertTrue("width $width uses $used", used <= width)
        }
    }

    // ---- Fernseher -------------------------------------------------------------------------------

    @Test
    fun `a television always gets the rail and a safe area`() {
        val tv = AdaptiveInfo(widthDp = 960, isTelevision = true)
        assertTrue(tv.useNavigationRail)
        assertEquals(2, tv.homeColumns)
        assertEquals(48, tv.safeAreaHorizontalDp)
        assertEquals(27, tv.safeAreaVerticalDp)
        assertEquals(880, tv.contentMaxWidthDp)
        assertEquals(0, tv.contentSidePaddingDp)
    }

    @Test
    fun `a television uses the rail even at a width that would be compact`() {
        assertTrue(AdaptiveInfo(widthDp = 500, isTelevision = true).useNavigationRail)
    }

    @Test
    fun `television mode is read from the ui mode type and ignores other bits`() {
        val tv = Configuration.UI_MODE_TYPE_TELEVISION
        assertTrue(isTelevisionUiMode(tv))
        assertTrue(isTelevisionUiMode(tv or Configuration.UI_MODE_NIGHT_YES))
        assertFalse(isTelevisionUiMode(Configuration.UI_MODE_TYPE_NORMAL))
        assertFalse(isTelevisionUiMode(Configuration.UI_MODE_TYPE_NORMAL or Configuration.UI_MODE_NIGHT_YES))
        assertFalse(isTelevisionUiMode(Configuration.UI_MODE_TYPE_WATCH))
    }

    // ---- Navigationsleiste -------------------------------------------------------------------------

    @Test
    fun `the rail lists the six sections in order and not the upload review`() {
        assertEquals(
            listOf(
                DashboardSubScreen.Home,
                DashboardSubScreen.UrlScan,
                DashboardSubScreen.CustomFileScan,
                DashboardSubScreen.InstalledApps,
                DashboardSubScreen.SavedScans,
                DashboardSubScreen.Settings
            ),
            RailDestinations.screens
        )
        assertFalse(DashboardSubScreen.UploadReview in RailDestinations.screens)
    }

    @Test
    fun `every screen has exactly one highlighted rail entry`() {
        for (screen in DashboardSubScreen.entries) {
            val selected = RailDestinations.selectedFor(screen)
            assertTrue("$screen -> $selected", selected in RailDestinations.screens)
        }
        assertEquals(
            DashboardSubScreen.InstalledApps,
            RailDestinations.selectedFor(DashboardSubScreen.UploadReview)
        )
        assertEquals(DashboardSubScreen.Settings, RailDestinations.selectedFor(DashboardSubScreen.Settings))
    }
}
