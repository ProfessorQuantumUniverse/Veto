package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.ui.components.androidVersion
import com.quantum_prof.vtscansuite.ui.components.gapHeight
import com.quantum_prof.vtscansuite.ui.components.hashBytes
import com.quantum_prof.vtscansuite.ui.components.rankShare
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataViewsTest {
    @Test
    fun `android versions have the right names`() {
        val names = mapOf(21 to "5.0", 28 to "9", 29 to "10", 30 to "11", 31 to "12", 32 to "12L", 33 to "13", 36 to "16", 19 to null, 99 to null)
        names.forEach { (api, name) -> assertEquals(name, androidVersion(api)) }
    }

    @Test
    fun `ranks sit on a scale of powers of ten`() {
        assertEquals(0f, rankShare(1), 0.001f)
        assertEquals(0.5f, rankShare(1_000), 0.001f)
        assertEquals(1f, rankShare(1_000_000), 0.001f)
        assertEquals(1f, rankShare(9_000_000), 0.001f)
        assertEquals(0f, rankShare(0), 0.001f)
    }

    @Test
    fun `a hash that is none draws nothing`() {
        assertEquals(listOf(0, 255, 16), hashBytes("00ff10"))
        assertEquals(emptyList<Int>(), hashBytes("not a hash"))
    }

    @Test
    fun `longer gaps are taller but decades still fit`() {
        assertTrue(gapHeight(2) < gapHeight(40))
        assertTrue(gapHeight(20_000).value < 60)
    }
}
