package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.ui.components.votering.RingTimeline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RingTimelineTest {

    @Test
    fun `nothing moves during the quiet`() {
        for (seat in 0 until 72) assertEquals(0f, RingTimeline.seated(seat, 72, RingTimeline.QUIET), 0f)
    }

    @Test
    fun `everyone is seated before the verdict shows`() {
        for (count in listOf(1, 5, 72)) for (seat in 0 until count) {
            assertEquals(1f, RingTimeline.seated(seat, count, RingTimeline.CAST_END), 0.001f)
        }
        assertEquals(0f, RingTimeline.raised(0, 3, RingTimeline.CAST_END), 0f)
        assertEquals(0f, RingTimeline.verdict(RingTimeline.CAST_END), 0f)
    }

    @Test
    fun `vetoes spring past their place and all rest at the end`() {
        for (count in listOf(1, 3, 40)) {
            for (rank in 0 until count) assertEquals(1f, RingTimeline.raised(rank, count, RingTimeline.END), 0.001f)
            val peak = (850..1250).maxOf { RingTimeline.raised(0, count, it.toFloat()) }
            assertTrue("peak $peak", peak > 1.05f)
        }
        assertEquals(400f, RingTimeline.END - RingTimeline.CAST_END, 0f)
    }

    @Test
    fun `the ring closes once and opens again`() {
        assertEquals(0f, RingTimeline.closing(RingTimeline.CAST_END), 0.001f)
        assertEquals(0f, RingTimeline.closing(RingTimeline.END), 0.001f)
        assertTrue((850..1250).maxOf { RingTimeline.closing(it.toFloat()) } > 0.99f)
    }

    @Test
    fun `never more than three hits`() {
        assertEquals(listOf(0, 1, 3, 3), listOf(0, 1, 3, 40).map { RingTimeline.hits(it).size })
        assertTrue(RingTimeline.hits(40).all { it in RingTimeline.CAST_END..RingTimeline.END })
    }
}
