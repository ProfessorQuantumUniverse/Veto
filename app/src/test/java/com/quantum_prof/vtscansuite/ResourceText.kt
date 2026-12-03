package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.scan.TextSource
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/**
 * Reads the app's real string resources without Android, so text helpers are tested against
 * the shipped wording. Resource IDs are mapped back to names through the generated `R.string`.
 */
object ResourceText {

    private val idToName: Map<Int, String> by lazy {
        R.string::class.java.fields.associate { it.getInt(null) to it.name }
    }

    /** `values` for English, `values-tr` for Turkish, etc. */
    fun strings(folder: String = "values"): Map<String, String> = parse(folder, "string")

    /** Names marked `translatable="false"` (brand names), which locales must not override. */
    fun untranslatable(folder: String = "values"): Set<String> {
        val nodes = load(folder).getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) as Element }
            .filter { it.getAttribute("translatable") == "false" }
            .map { it.getAttribute("name") }
            .toSet()
    }

    /** Plural names with their quantity items, e.g. `quota_apps_left` → {one=…, other=…}. */
    fun plurals(folder: String = "values"): Map<String, Map<String, String>> {
        val doc = load(folder)
        val nodes = doc.getElementsByTagName("plurals")
        return (0 until nodes.length).associate { i ->
            val el = nodes.item(i) as Element
            val items = el.getElementsByTagName("item")
            el.getAttribute("name") to (0 until items.length).associate { j ->
                val item = items.item(j) as Element
                item.getAttribute("quantity") to unescape(item.textContent)
            }
        }
    }

    private val pluralIdToName: Map<Int, String> by lazy {
        R.plurals::class.java.fields.associate { it.getInt(null) to it.name }
    }

    /** The shipped languages: English (default), Turkish, German. */
    val LOCALE_FOLDERS = listOf("values", "values-tr", "values-de")

    fun source(folder: String = "values"): TextSource {
        val table = strings(folder)
        val pluralTable = plurals(folder)
        val locale = if (folder == "values") Locale.ENGLISH else Locale.forLanguageTag(folder.removePrefix("values-"))
        fun format(raw: String, args: Array<out Any>) = if (args.isEmpty()) raw else String.format(locale, raw, *args)
        return object : TextSource {
            override fun get(id: Int, vararg args: Any): String {
                val name = idToName[id] ?: error("Unknown string id $id")
                return format(table[name] ?: error("String '$name' missing in $folder"), args)
            }

            override fun plural(id: Int, count: Int, vararg args: Any): String {
                val name = pluralIdToName[id] ?: error("Unknown plural id $id")
                val forms = pluralTable[name] ?: error("Plural '$name' missing in $folder")
                return format(forms[quantityOf(count)] ?: forms.getValue("other"), args)
            }
        }
    }

    /** CLDR integer rule shared by English, Turkish and German: "one" for 1, else "other". */
    fun quantityOf(count: Int): String = if (count == 1) "one" else "other"

    private fun parse(folder: String, tag: String): Map<String, String> {
        val nodes = load(folder).getElementsByTagName(tag)
        return (0 until nodes.length).associate { i ->
            val el = nodes.item(i) as Element
            el.getAttribute("name") to unescape(el.textContent)
        }
    }

    private fun load(folder: String) = DocumentBuilderFactory.newInstance()
        .newDocumentBuilder()
        .parse(resFile(folder))

    private fun resFile(folder: String): File {
        // Gradle runs unit tests with the module directory as working directory.
        val candidates = listOf("src/main/res/$folder/strings.xml", "app/src/main/res/$folder/strings.xml")
        return candidates.map(::File).firstOrNull { it.isFile }
            ?: error("strings.xml for $folder not found from ${File(".").absolutePath}")
    }

    /** Android's escapes as aapt2 resolves them for the cases this app uses. */
    private fun unescape(s: String): String = s.trim()
        .removeSurrounding("\"")
        .replace("\\'", "'")
        .replace("\\\"", "\"")
        .replace("\\n", "\n")
        .replace("\\@", "@")
        .replace("\\?", "?")
}
