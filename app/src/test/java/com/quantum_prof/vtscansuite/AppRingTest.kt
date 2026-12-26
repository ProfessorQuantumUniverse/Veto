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
}
