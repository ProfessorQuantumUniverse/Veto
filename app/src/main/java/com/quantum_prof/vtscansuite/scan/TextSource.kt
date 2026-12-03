// scan/TextSource.kt
package com.quantum_prof.vtscansuite.scan

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

/**
 * Liefert übersetzte Texte zu einer String-Ressource. Die Texthelfer ([BulkCheckText],
 * [UploadText], [ErrorText]) brauchen so keinen [Context] und bleiben ohne Android testbar; die
 * Tests lesen dafür die echte `strings.xml`.
 */
interface TextSource {
    fun get(@StringRes id: Int, vararg args: Any): String

    /** Die zur Anzahl [count] passende Pluralform (eins, viele, …) der Sprache. */
    fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String
}

/** Die Texte in der Sprache dieses [Context]. */
fun Context.asTextSource(): TextSource = object : TextSource {
    override fun get(id: Int, vararg args: Any): String = getString(id, *args)
    override fun plural(id: Int, count: Int, vararg args: Any): String =
        resources.getQuantityString(id, count, *args)
}
