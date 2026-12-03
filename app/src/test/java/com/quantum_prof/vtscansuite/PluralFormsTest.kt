package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.scan.BulkCheckText
import com.quantum_prof.vtscansuite.scan.StopReason
import org.junit.Assert.assertEquals
import org.junit.Test

/** Counts pick the right word form: "1 app", "2 apps"; German verbs agree with the count. */
class PluralFormsTest {

    private val en = ResourceText.source("values")
    private val tr = ResourceText.source("values-tr")
    private val de = ResourceText.source("values-de")

    @Test
    fun `app counts in three languages`() {
        assertEquals("1 app", en.plural(R.plurals.applist_count_apps, 1, 1))
        assertEquals("2 apps", en.plural(R.plurals.applist_count_apps, 2, 2))
        assertEquals("1 App", de.plural(R.plurals.applist_count_apps, 1, 1))
        assertEquals("2 Apps", de.plural(R.plurals.applist_count_apps, 2, 2))
        // Turkish nouns stay singular after a number.
        assertEquals("1 uygulama", tr.plural(R.plurals.applist_count_apps, 1, 1))
        assertEquals("2 uygulama", tr.plural(R.plurals.applist_count_apps, 2, 2))
    }

    @Test
    fun `result counts use singular for one`() {
        assertEquals("1 engine analyzed", en.plural(R.plurals.res_engines_analyzed, 1, 1))
        assertEquals("70 engines analyzed", en.plural(R.plurals.res_engines_analyzed, 70, 70))
        assertEquals("1 Regel hat angeschlagen", de.plural(R.plurals.res_rules_matched, 1, 1))
        assertEquals("3 Regeln haben angeschlagen", de.plural(R.plurals.res_rules_matched, 3, 3))
        assertEquals("+1 more field", en.plural(R.plurals.res_more_fields, 1, 1))
        assertEquals("1 entry", en.plural(R.plurals.res_n_entries, 1, 1))
        assertEquals("0 entries", en.plural(R.plurals.res_n_entries, 0, 0))
    }

    @Test
    fun `the bulk summary agrees with the number of unreadable apps`() {
        fun summary(failed: Int) = BulkCheckState.Finished(
            checked = 5, unknown = 0, flagged = 0, failed = failed, remainingApps = 0, reason = StopReason.COMPLETED
        )
        assertEquals(true, BulkCheckText.summary(de, summary(1)).contains(", 1 konnte nicht gelesen werden"))
        assertEquals(true, BulkCheckText.summary(de, summary(2)).contains(", 2 konnten nicht gelesen werden"))
        assertEquals(true, BulkCheckText.summary(en, summary(1)).contains(", 1 could not be read"))
    }

    @Test
    fun `retry hint and remaining requests`() {
        assertEquals("VirusTotal asked to wait about 1 second.", en.plural(R.plurals.upload_retry_hint, 1, 1L))
        assertEquals("VirusTotal asked to wait about 30 seconds.", en.plural(R.plurals.upload_retry_hint, 30, 30L))
        assertEquals(
            "Only 1 request is left today. The run stops when it is used up and continues tomorrow.",
            en.plural(R.plurals.dash_run_requests_left, 1, 1)
        )
    }
}
