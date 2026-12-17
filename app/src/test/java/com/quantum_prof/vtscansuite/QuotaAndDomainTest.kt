package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.CommentData
import com.quantum_prof.vtscansuite.data.model.CommentsResponse
import com.quantum_prof.vtscansuite.data.model.DomainReportResponse
import com.quantum_prof.vtscansuite.data.model.Quota
import com.quantum_prof.vtscansuite.data.model.UserQuotaResponse
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.data.repository.dailyQuotaOf
import com.quantum_prof.vtscansuite.di.NetworkModule
import com.quantum_prof.vtscansuite.domain.repository.DailyQuota
import com.quantum_prof.vtscansuite.scan.BulkCheckPlan
import com.quantum_prof.vtscansuite.ui.results.DomainInfo
import com.quantum_prof.vtscansuite.ui.results.domainAgeDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuotaAndDomainTest {

    private val json = NetworkModule.provideJson()

    // ---- Kontingent ----

    @Test
    fun userObjectYieldsDailyQuotaAndDropsPersonalFields() {
        val body = """
            {"data": {"id": "someone", "type": "user", "attributes": {
              "email": "someone@example.com", "apikey": "secret",
              "quotas": {
                "api_requests_daily":   {"allowed": 500,   "used": 42},
                "api_requests_hourly":  {"allowed": 240,   "used": 3},
                "api_requests_monthly": {"allowed": 15500, "used": 900}
              }}}}
        """.trimIndent()
        val parsed = json.decodeFromString(UserQuotaResponse.serializer(), body)
        assertEquals(DailyQuota(used = 42, allowed = 500), dailyQuotaOf(parsed.data.attributes.quotas))
    }

    @Test
    fun missingOrZeroDailyQuotaFallsBackToLocalCounting() {
        assertNull(dailyQuotaOf(emptyMap()))
        assertNull(dailyQuotaOf(mapOf("api_requests_daily" to Quota(allowed = 0, used = 5))))
    }

    @Test
    fun premiumSizedQuotaIsClampedToInt() {
        val q = dailyQuotaOf(mapOf("api_requests_daily" to Quota(allowed = 1_000_000_000_000, used = 7)))
        assertEquals(DailyQuota(used = 7, allowed = Int.MAX_VALUE), q)
    }

    @Test
    fun bulkPlanUsesRealDailyLimit() {
        // Premium-Schlüssel: viel Luft, die Obergrenze pro Lauf greift.
        assertEquals(ApiBudgetRepository.MAX_PER_RUN, BulkCheckPlan.allowance(usedToday = 600, dailyLimit = 20_000))
        // Kleiner Rest vom echten Limit.
        assertEquals(3, BulkCheckPlan.allowance(usedToday = 997, dailyLimit = 1_000))
        assertEquals(0, BulkCheckPlan.allowance(usedToday = 1_200, dailyLimit = 1_000))
    }

    // ---- Domain ----

    @Test
    fun hostIsTakenFromScannedUrl() {
        assertEquals("login.example.com", DomainInfo.hostOf("https://Login.Example.com/path?q=1"))
        assertEquals("example.org", DomainInfo.hostOf("example.org/download.apk"))
    }

    @Test
    fun ipAddressesAndJunkHaveNoDomainReport() {
        assertNull(DomainInfo.hostOf("http://192.168.1.10/admin"))
        assertNull(DomainInfo.hostOf("http://[2001:db8::1]/"))
        assertNull(DomainInfo.hostOf("http://localhost:8080"))
        assertNull(DomainInfo.hostOf(null))
        assertNull(DomainInfo.hostOf("   "))
    }

    @Test
    fun domainAgeIsComputedInDays() {
        val now = 1_800_000_000L
        assertEquals(0L, domainAgeDays(now - 3_600, now))
        assertEquals(12L, domainAgeDays(now - 12 * 86_400 - 5, now))
        assertNull(domainAgeDays(now + 86_400, now))
    }

    @Test
    fun commentsParseWithAndWithoutOptionalFields() {
        val body = """
            {"meta": {"cursor": "abc"}, "data": [
              {"id": "f-1", "type": "comment", "links": {"self": "x"}, "attributes": {
                "date": 1765000000, "text": "Dropper, see #trojan", "html": "<b>x</b>",
                "tags": ["trojan"], "votes": {"positive": 3, "negative": 1, "abuse": 0}}},
              {"id": "f-2", "type": "comment", "attributes": {"text": "ok"}}
            ]}
        """.trimIndent()
        val comments = json.decodeFromString(CommentsResponse.serializer(), body).data
        assertEquals(2, comments.size)
        assertEquals(listOf("trojan"), comments[0].attributes.tags)
        assertEquals(3, comments[0].attributes.votes?.positive)
        assertNull(comments[1].attributes.date)
        assertEquals(emptyList<CommentData>(), json.decodeFromString(CommentsResponse.serializer(), """{"data": []}""").data)
    }

    @Test
    fun domainReportParsesWithMissingFields() {
        val body = """
            {"data": {"id": "example.com", "type": "domain", "attributes": {
              "last_analysis_stats": {"harmless": 60, "malicious": 2, "suspicious": 1, "undetected": 10},
              "creation_date": 1765000000,
              "popularity_ranks": {"Tranco": {"rank": 1234, "timestamp": 1}, "Majestic": {"timestamp": 1}},
              "categories": {"Vendor A": "phishing"},
              "unknown_future_field": {"x": 1}
            }}}
        """.trimIndent()
        val a = json.decodeFromString(DomainReportResponse.serializer(), body).data.attributes
        assertEquals(2, a.lastAnalysisStats.malicious)
        assertEquals(1765000000L, a.creationDate)
        assertEquals(1234, a.popularityRanks["Tranco"]?.rank)
        assertNull(a.popularityRanks["Majestic"]?.rank)
        assertNull(a.registrar)
    }
}
