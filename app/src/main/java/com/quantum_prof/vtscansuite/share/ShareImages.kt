// share/ShareImages.kt
package com.quantum_prof.vtscansuite.share

import android.content.ClipData
import android.content.ComponentName
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.quantum_prof.vtscansuite.MainActivity
import java.io.File
import java.io.IOException

/** Gibt nur frei, was in [ShareImages] liegt, und nur an die App, die der Nutzer auswählt. */
class ShareImageProvider : FileProvider()

/** Fertige Teilen-Bilder: ein eigener Ordner im Cache, der sich selbst leert. */
object ShareImages {
    private const val FOLDER = "share_images"

    /** So lange darf eine andere App ein geteiltes Bild noch lesen. */
    internal const val KEPT_MS = 60 * 60 * 1000L

    private fun folder(context: Context) = File(context.cacheDir, FOLDER)

    fun authority(context: Context) = "${context.packageName}.share"

    /** Legt das Bild ab. Der Dateiname verrät nichts über den Bericht. */
    @Throws(IOException::class)
    fun save(context: Context, image: Bitmap): Uri = FileProvider.getUriForFile(context, authority(context), write(context, image))

    internal fun write(context: Context, image: Bitmap, now: Long = System.currentTimeMillis()): File {
        deleteOld(context, now)
        val folder = folder(context)
        if (!folder.isDirectory && !folder.mkdirs()) throw IOException("No room for the picture")
        val file = File(folder, "veto-report-$now.png")
        try {
            file.outputStream().use {
                if (!image.compress(Bitmap.CompressFormat.PNG, 100, it)) throw IOException("The picture couldn't be written")
            }
        } catch (e: IOException) {
            file.delete()
            throw e
        }
        return file
    }

    fun deleteOld(context: Context, now: Long = System.currentTimeMillis()) {
        folder(context).listFiles()?.forEach {
            // Eine zurückgestellte Uhr darf nichts ewig liegen lassen.
            if (now - it.lastModified() !in -KEPT_MS..KEPT_MS) it.delete()
        }
    }
}

/** Das Leserecht gilt nur für dieses eine Bild. */
internal fun imageIntent(context: Context, image: Uri): Intent = chooser(
    context,
    Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, image)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        .apply { clipData = ClipData.newRawUri(null, image) }
)

internal fun textIntent(context: Context, text: String): Intent = chooser(
    context, Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
)

/** Veto selbst steht nicht zur Wahl: Es würde seinen eigenen Bericht prüfen. */
private fun chooser(context: Context, send: Intent): Intent = Intent.createChooser(send, null)
    .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, MainActivity::class.java)))

/**
 * Ob eine geteilte Datei wirklich von einer anderen App kommt. Über einen Pfad oder Vetos eigene
 * Freigaben könnte jemand sonst Vetos eigene Dateien prüfen und hochladen lassen.
 */
internal fun isForeignShare(uri: Uri, packageName: String): Boolean {
    if (uri.scheme != ContentResolver.SCHEME_CONTENT) return false
    // „10@com.example“: davor kann ein Nutzerprofil stehen.
    val authority = uri.authority?.substringAfterLast('@') ?: return false
    return authority != packageName && !authority.startsWith("$packageName.")
}
