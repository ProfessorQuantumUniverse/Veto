package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.AppScanOutcome
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.dashboard.appRingOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppRingTest {

    @Test
    fun `system apps and outdated records do not count`() {
        val (a, b, c) = DemoApps.apps(3)
        val ring = appRingOf(
            listOf(a, b, c.copy(isSystem = true)),
            listOf(DemoApps.record(a), DemoApps.record(b, malicious = 4, versionCode = 99), DemoApps.record(c, malicious = 9))
                .associateBy { it.packageName }
        )
        assertEquals(2, ring.apps)
        assertEquals(1, ring.checked)
        assertEquals(0, ring.vetoes)
        assertEquals(listOf(Vote.CLEAR, Vote.OPEN), ring.ballots.map { it.vote })
    }

    @Test
    fun `every outcome has its own look`() {
        val apps = DemoApps.apps(6)
        val records = listOf(
            DemoApps.record(apps[0], malicious = 1, suspicious = 3),
            DemoApps.record(apps[1], suspicious = 1),
            DemoApps.record(apps[2], total = 0, outcome = AppScanOutcome.UNKNOWN),
            DemoApps.record(apps[3], total = 0),
            DemoApps.record(apps[4])
        ).associateBy { it.packageName }
        val ring = appRingOf(apps.shuffled(), records)
        assertEquals(
            listOf(Vote.VETO, Vote.DOUBT, Vote.ABSTAINED, Vote.ABSTAINED, Vote.CLEAR, Vote.OPEN),
            ring.ballots.map { it.vote }
        )
        assertEquals(listOf(5, 2, 1, 1), listOf(ring.checked, ring.unknown, ring.vetoes, ring.doubts))
    }

    @Test
    fun `many apps are grouped but a veto stays visible`() {
        val apps = DemoApps.apps(400)
        val ring = appRingOf(apps, DemoApps.records(apps, checked = 400, vetoes = setOf(123)))
        assertEquals(72, ring.ballots.size)
        assertTrue(ring.isGrouped)
        assertEquals(1, ring.ballots.count { it.vote == Vote.VETO })
        assertFalse(appRingOf(DemoApps.apps(72), emptyMap()).isGrouped)
    }

    @Test
    fun `a grouped ring fills with the share of checked apps`() {
        val apps = DemoApps.apps(399)
        fun filled(checked: Int) = appRingOf(apps, DemoApps.records(apps, checked)).ballots.map { it.vote != Vote.OPEN }
        listOf(0 to 0, 1 to 1, 14 to 3, 200 to 37, 398 to 71, 399 to 72).forEach { (checked, seats) ->
            // Von oben an ohne Lücke, egal wo im Alphabet die geprüften Apps stehen.
            assertEquals("$checked", List(72) { it < seats }, filled(checked))
        }
        val scattered = apps.filterIndexed { i, _ -> i % 28 == 5 }.associate { it.packageName to DemoApps.record(it) }
        assertEquals(List(72) { it < 3 }, appRingOf(apps, scattered).ballots.map { it.vote != Vote.OPEN })
    }

    @Test
    fun `a single veto never disappears in a grouped ring`() {
        val apps = DemoApps.apps(399)
        for (checked in listOf(1, 2, 14, 100, 399)) for (veto in setOf(0, checked / 2, checked - 1)) {
            val unknown = (0 until checked).filter { it % 2 == 0 }.toSet() - veto
            val ring = appRingOf(apps, DemoApps.records(apps, checked, unknown, vetoes = setOf(veto)))
            assertTrue("$veto of $checked", ring.ballots.any { it.vote == Vote.VETO })
        }
    }
}
