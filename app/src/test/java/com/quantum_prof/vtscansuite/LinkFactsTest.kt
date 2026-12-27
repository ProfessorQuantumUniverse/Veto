package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.DomainAttributes
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.ui.results.HANDLED_ATTR_KEYS
import com.quantum_prof.vtscansuite.ui.results.certificateOf
import com.quantum_prof.vtscansuite.ui.results.descriptionOf
import com.quantum_prof.vtscansuite.ui.results.imitationsOf
import com.quantum_prof.vtscansuite.ui.results.trackersOf
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Feldnamen und Aufbau wie in der Doku: docs.virustotal.com/reference/url-object und domains-object. */
class LinkFactsTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true }

    private fun link(attributes: String) = json.decodeFromString<FileReportResponse>(
        """{"data":{"id":"a","type":"url","attributes":{$attributes}}}"""
    ).data

    @Test
    fun `a documented url report is read completely`() {
        val data = link(
            """
            "url": "http://a.example/", "last_final_url": "https://b.example/login", "redirection_chain": ["http://a.example/"],
            "categories": {"Demo": "business"}, "title": "Login", "has_content": true, "tags": ["demo"], "reputation": 0,
            "first_submission_date": 1, "last_submission_date": 2, "last_analysis_date": 3, "last_modification_date": 1700000000,
            "last_analysis_stats": {}, "last_analysis_results": {}, "total_votes": {"harmless": 0, "malicious": 0}, "times_submitted": 1,
            "last_http_response_code": 200, "last_http_response_content_length": 5, "last_http_response_content_sha256": "ff",
            "last_http_response_cookies": {"sid": "1"}, "last_http_response_headers": {"Server": "demo"}, "outgoing_links": [],
            "html_meta": {"Description": ["", "Hello"], "viewport": ["w"]},
            "targeted_brand": {"Engine A": "PayPal", "Engine B": "paypal", "Engine C": "Other"},
            "trackers": {"Demo Analytics": [{"id": "X-1", "timestamp": 5, "url": "https://t.example/a.js"}, {"id": "X-1", "timestamp": 9}]}
            """
        )
        val a = data.attributes
        assertEquals("https://b.example/login", a.finalUrl)
        assertEquals("Hello", descriptionOf(a.htmlMeta))
        assertEquals(listOf("PayPal" to 2, "Other" to 1), imitationsOf(a.targetedBrand).map { it.brand to it.engines.size })
        val tracker = trackersOf(a.trackers).single()
        assertEquals(listOf("X-1"), tracker.ids)
        assertEquals(9L, tracker.lastSeen)
        // Nichts Dokumentiertes landet mehr unter „Everything else“.
        assertEquals(emptySet<String>(), data.attributesRaw.keys - HANDLED_ATTR_KEYS)
    }

    @Test
    fun `an unexpected shape costs one detail, never the report`() {
        val a = link(
            """"url": "http://a.example/", "targeted_brand": "x", "trackers": [1], "html_meta": null,
               "last_http_response_headers": ["y"], "last_http_response_cookies": 5"""
        ).attributes
        assertEquals("http://a.example/", a.url)
        assertTrue(imitationsOf(a.targetedBrand).isEmpty() && trackersOf(a.trackers).isEmpty())
        assertNull(descriptionOf(a.htmlMeta))
        assertTrue(trackersOf(json.parseToJsonElement("""{"T": {"id": 1}}""")).single().ids.isEmpty())
    }

    @Test
    fun `the website certificate names its issuer and dates`() {
        val a = json.decodeFromString<DomainAttributes>(
            """{"first_seen_date": 7, "last_https_certificate": {"issuer": {"C": "US", "O": "Demo CA", "CN": "R1"},
               "validity": {"not_before": "2026-01-02 08:51:43", "not_after": "2026-04-02 08:51:42"}}}"""
        )
        assertEquals(7L, a.firstSeenDate)
        val certificate = certificateOf(a.lastHttpsCertificate)!!
        assertEquals("Demo CA", certificate.issuer)
        assertEquals(90L, (certificate.until!! - certificate.from!!) / 86_400)
        assertNull(certificateOf(json.parseToJsonElement("""{"validity": {"not_after": "soon"}}""")))
    }
}
