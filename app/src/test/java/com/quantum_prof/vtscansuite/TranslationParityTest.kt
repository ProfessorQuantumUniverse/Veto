package com.quantum_prof.vtscansuite

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Turkish and German must match the English baseline key for key, placeholder for placeholder
 * and plural for plural. A new English string fails these tests until it is translated (or
 * marked translatable="false"), so no string can be added for one language only.
 */
class TranslationParityTest {

    private val fixed = ResourceText.untranslatable("values")
    private val en = ResourceText.strings("values") - fixed
    private val enPlurals = ResourceText.plurals("values")
    private val translations = listOf("values-tr", "values-de")
    private val placeholder = Regex("""%(\d+\$)?[-#+ 0,(]*\d*(\.\d+)?[sdfx]""")

    private fun placeholders(s: String) = placeholder.findAll(s).map { it.value }.sorted().toList()

    /**
     * Strings that are the same in a translation as in English on purpose: product names,
     * file formats, protocol terms and loan words that the language uses unchanged.
     */
    private val sameAsEnglish = mapOf(
        "values-tr" to setOf(
            "dash_overlay_eta", "res_vendors_detections" // separators only
        ),
        "values-de" to setOf(
            "dash_overlay_eta", "res_vendors_detections", // separators only
            "nav_links", "nav_apps", // "Links", "Apps" are German UI words
            "applist_details", "detail_version", "res_name", "res_tags", "res_sandbox", "res_reputation",
            "dash_detail_engines", "settings_uploads", // loan words used unchanged in German UIs
            "err_with_detail" // "%1$s\nDetails: %2$s": "Details" is German too
        )
    )

    @Test
    fun `every language has exactly the english string and plural keys`() {
        for (folder in translations) {
            val tr = ResourceText.strings(folder)
            assertEquals("$folder misses", emptySet<String>(), en.keys - tr.keys)
            assertEquals("$folder has extra", emptySet<String>(), tr.keys - en.keys)
            assertEquals("$folder must not override brand names", emptySet<String>(), tr.keys.intersect(fixed))
            assertEquals("$folder plurals", enPlurals.keys, ResourceText.plurals(folder).keys)
        }
    }

    @Test
    fun `placeholders match in every translated string`() {
        for (folder in translations) {
            val tr = ResourceText.strings(folder)
            for ((name, value) in en) {
                assertEquals("$folder placeholders of '$name'", placeholders(value), placeholders(tr.getValue(name)))
            }
        }
    }

    @Test
    fun `every plural has one and other forms with compatible placeholders`() {
        for (folder in ResourceText.LOCALE_FOLDERS) {
            for ((name, forms) in ResourceText.plurals(folder)) {
                assertTrue("$folder '$name' needs 'one' and 'other'", forms.keys.containsAll(listOf("one", "other")))
                val enOther = placeholders(enPlurals.getValue(name).getValue("other"))
                assertEquals("$folder '$name' other", enOther, placeholders(forms.getValue("other")))
                for ((quantity, text) in forms) {
                    // The "one" form may leave out the number ("the app you selected").
                    assertTrue("$folder '$name' $quantity: $text", enOther.containsAll(placeholders(text)))
                }
            }
        }
    }

    @Test
    fun `translations format with the english argument types`() {
        val sample = mapOf('d' to 2, 's' to "x", 'f' to 1.5, 'x' to 255)
        for (folder in ResourceText.LOCALE_FOLDERS) {
            val locale = if (folder == "values") Locale.ENGLISH else Locale.forLanguageTag(folder.removePrefix("values-"))
            val tr = ResourceText.strings(folder)
            for ((name, value) in en) {
                val args = placeholder.findAll(value).sortedBy { it.groupValues[1] }
                    .map { sample.getValue(it.value.last()) }.toList().toTypedArray()
                if (args.isEmpty()) continue
                String.format(locale, tr.getValue(name), *args) // throws on a type mismatch
            }
        }
    }

    @Test
    fun `no string is empty or mis-encoded`() {
        for (folder in ResourceText.LOCALE_FOLDERS) {
            val all = ResourceText.strings(folder) + ResourceText.plurals(folder)
                .flatMap { (n, forms) -> forms.map { (q, t) -> "$n/$q" to t } }
            for ((name, value) in all) {
                assertFalse("empty '$name' in $folder", value.isBlank())
                // U+00C3 / U+00C4 / U+00C5 followed by a continuation char is UTF-8 read as Latin-1.
                assertFalse("mojibake in '$name' ($folder): $value", Regex("[\u00C3\u00C4\u00C5][\u0080-\u00BF]").containsMatchIn(value))
                assertFalse("replacement char in '$name' ($folder)", value.contains('\uFFFD'))
            }
        }
    }

    @Test
    fun `no string is left in english unless it is listed as the same word`() {
        for (folder in translations) {
            val tr = ResourceText.strings(folder)
            val allowed = sameAsEnglish.getValue(folder)
            val same = en.filter { (name, value) -> tr[name] == value }.keys
            assertEquals("$folder strings identical to English", emptySet<String>(), same - allowed)
            assertEquals("$folder allow-list entries that are translated now", emptySet<String>(), allowed - same)
            val samePlurals = enPlurals.filter { (name, forms) -> ResourceText.plurals(folder)[name] == forms }.keys
            assertEquals("$folder plurals identical to English", emptySet<String>(), samePlurals)
        }
    }
}
