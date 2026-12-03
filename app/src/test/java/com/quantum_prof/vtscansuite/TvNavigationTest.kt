package com.quantum_prof.vtscansuite

import androidx.compose.ui.input.key.Key
import com.quantum_prof.vtscansuite.ui.adaptive.TextEntryState
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardSubScreen
import com.quantum_prof.vtscansuite.ui.dashboard.HomeCards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvNavigationTest {

    @Test
    fun `every home card maps to its screen and back`() {
        HomeCards.screens.forEachIndexed { i, screen -> assertEquals(i, HomeCards.indexOf(screen)) }
        assertEquals(HomeCards.NONE, HomeCards.indexOf(DashboardSubScreen.Home))
    }

    @Test
    fun `focus returns to the last card only when going back home`() {
        val apps = HomeCards.indexOf(DashboardSubScreen.InstalledApps)
        assertEquals(apps, HomeCards.restoreTarget(DashboardSubScreen.Home, apps))
        assertEquals(HomeCards.NONE, HomeCards.restoreTarget(DashboardSubScreen.UrlScan, apps))
        assertEquals(HomeCards.NONE, HomeCards.restoreTarget(DashboardSubScreen.Home, HomeCards.NONE))
        assertEquals(HomeCards.NONE, HomeCards.restoreTarget(DashboardSubScreen.Home, 99))
    }

    @Test
    fun `focus waits until the 90 ms fade-out is over`() {
        assertTrue(HomeCards.FOCUS_AFTER_TRANSITION_MS > 90)
    }

    @Test
    fun `on tv a field is read-only until OK is pressed and stops on focus loss`() {
        val state = TextEntryState(deferUntilConfirmed = true)
        assertTrue(state.readOnly)
        assertFalse(state.confirmHintVisible)
        state.focused = true
        assertTrue(state.confirmHintVisible)
        state.start()
        assertFalse(state.readOnly)
        assertFalse(state.confirmHintVisible)
        state.stop()
        assertTrue(state.readOnly)
    }

    @Test
    fun `on phones and tablets a field is always editable and shows no hint`() {
        val state = TextEntryState(deferUntilConfirmed = false)
        state.focused = true
        assertFalse(state.readOnly)
        assertFalse(state.confirmHintVisible)
        state.stop()
        assertFalse(state.readOnly)
    }

    @Test
    fun `remote OK keys start text entry and arrows do not`() {
        assertTrue(TextEntryState.isConfirmKey(Key.DirectionCenter))
        assertTrue(TextEntryState.isConfirmKey(Key.Enter))
        assertTrue(TextEntryState.isConfirmKey(Key.NumPadEnter))
        for (k in listOf(Key.DirectionDown, Key.DirectionUp, Key.DirectionLeft, Key.DirectionRight, Key.Back)) {
            assertFalse(TextEntryState.isConfirmKey(k))
        }
    }
}
