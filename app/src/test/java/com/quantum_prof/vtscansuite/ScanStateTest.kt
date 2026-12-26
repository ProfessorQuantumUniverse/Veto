package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository.Companion.nextRequestAt
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.scan.CancelStage
import com.quantum_prof.vtscansuite.ui.components.votering.ConsultTimeline
import com.quantum_prof.vtscansuite.ui.components.votering.RingScrub
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanStateTest {

    @Test
    fun `the fifth request waits for the first to be a minute old`() {
        assertNull(nextRequestAt(listOf(0, 1, 2), now = 10))
        assertEquals(60_000L, nextRequestAt(listOf(0, 1, 2, 3), now = 10))
        assertEquals(60_001L, nextRequestAt(listOf(0, 1, 2, 3, 4), now = 10))
        assertNull(nextRequestAt(listOf(0, 1, 2, 3), now = 60_000))
    }

    @Test
    fun `cancelling says what is already gone`() {
        assertEquals(CancelStage.BEFORE_UPLOAD, CancelStage.of(ScanPhase.CHECKING, isLink = false))
        assertEquals(CancelStage.BEFORE_SUBMIT, CancelStage.of(ScanPhase.CHECKING, isLink = true))
        assertEquals(CancelStage.WHILE_SENDING, CancelStage.of(ScanPhase.UPLOADING, isLink = false))
        assertEquals(CancelStage.WHILE_SENDING, CancelStage.of(ScanPhase.SUBMITTING, isLink = true))
        assertEquals(CancelStage.AFTER_UPLOAD, CancelStage.of(ScanPhase.ANALYZING, isLink = false))
    }

    @Test
    fun `the light runs once around in two seconds`() {
        val brightest = { clock: Float -> (0 until 72).maxBy { ConsultTimeline.light(it, 72, clock) } }
        assertEquals(0, brightest(0f))
        assertEquals(36, brightest(1_000f))
        assertEquals(0, brightest(2_000f))
        assertTrue((0 until 72).count { ConsultTimeline.light(it, 72, 700f) > 0f } < 20)
    }

    @Test
    fun `the segment under the finger rises most and its neighbours half`() {
        val lifts = (0 until 72).map { RingScrub.liftOf(it, position = 0.5f, count = 72) }
        assertEquals(1f, lifts[0], 0.001f)
        assertEquals(0.5f, lifts[1], 0.001f)
        assertEquals(0.5f, lifts[71], 0.001f)
        assertEquals(0f, lifts[2] + lifts[70] + lifts[36], 0.001f)
    }
}
