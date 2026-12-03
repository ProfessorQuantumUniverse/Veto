package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.scan.SharedUrlConsent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A URL shared from another app is only checked after an explicit confirmation, at most once. */
class SharedUrlConsentTest {

    private val checked = mutableListOf<String>()

    // Same wiring as DashboardViewModel.confirmSharedUrl(): only confirm() leads to a check.
    private val consent = SharedUrlConsent { it.startsWith("https://") || it.startsWith("http://") }
    private fun confirm() { consent.confirm()?.let { checked += it } }

    @Test
    fun `sharing alone checks nothing`() {
        consent.offer("https://example.com/a")
        assertEquals("https://example.com/a", consent.pending.value)
        assertEquals(emptyList<String>(), checked)
    }

    @Test
    fun `confirming checks the url exactly once`() {
        consent.offer("  https://example.com/a  ")
        confirm()
        confirm() // second tap, or a repeated confirm after recreation
        assertEquals(listOf("https://example.com/a"), checked)
        assertNull(consent.pending.value)
    }

    @Test
    fun `cancelling checks nothing, also when confirm comes afterwards`() {
        consent.offer("https://example.com/a")
        consent.cancel()
        confirm()
        assertEquals(emptyList<String>(), checked)
        assertNull(consent.pending.value)
    }

    @Test
    fun `a newer share replaces the waiting one and only it is checked`() {
        consent.offer("https://example.com/a")
        consent.offer("https://example.com/b")
        confirm()
        assertEquals(listOf("https://example.com/b"), checked)
    }

    @Test
    fun `text that is not a url is not offered`() {
        consent.offer("hello world")
        consent.offer("")
        consent.offer(null)
        assertNull(consent.pending.value)
        confirm()
        assertEquals(emptyList<String>(), checked)
    }
}
