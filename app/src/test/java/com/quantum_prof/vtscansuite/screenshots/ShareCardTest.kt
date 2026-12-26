package com.quantum_prof.vtscansuite.screenshots

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.quantum_prof.vtscansuite.DemoReports
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.share.SHARE_HEIGHT
import com.quantum_prof.vtscansuite.share.SHARE_WIDTH
import com.quantum_prof.vtscansuite.share.ShareImages
import com.quantum_prof.vtscansuite.share.ShareSheetContent
import com.quantum_prof.vtscansuite.share.ShareTarget
import com.quantum_prof.vtscansuite.share.defanged
import com.quantum_prof.vtscansuite.share.imageIntent
import com.quantum_prof.vtscansuite.share.isForeignShare
import com.quantum_prof.vtscansuite.share.renderShareCard
import com.quantum_prof.vtscansuite.share.shareCardOf
import com.quantum_prof.vtscansuite.share.shareTargetOf
import com.quantum_prof.vtscansuite.share.shareText
import com.quantum_prof.vtscansuite.ui.wording.Wording
import com.quantum_prof.vtscansuite.ui.wording.Words
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import java.io.File

/** Das Teilen-Bild: was darauf steht, was nicht, und wer es lesen darf. */
class ShareCardTest : ScreenshotTest() {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    private fun FileReportResponse.with(name: String? = null, url: String? = null, date: Long? = 1_781_000_000) =
        copy(data = data.copy(attributes = data.attributes.copy(meaningfulName = name, url = url, lastAnalysisDate = date)))

    private fun card(name: String, report: FileReportResponse, wording: Wording = Wording.VETO, shown: Boolean = false) {
        val target = shareTargetOf(report, "").takeIf { shown }
        val image = renderShareCard(app, shareCardOf(report, Words(app.resources, wording), target)).asAndroidBitmap()
        assertEquals(SHARE_WIDTH to SHARE_HEIGHT, image.width to image.height)
        image.captureRoboImage(
            "src/test/screenshots/share-$name.png",
            RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.001f))
        )
    }

    private val longName = "Quarterly-Invoice_final_version_2026-12_signed_and_approved_by_everyone_(copy 3).pdf.apk"

    @Test fun none() = card("0-vetoes", DemoReports.clean.with())
    @Test fun none_plain() = card("0-vetoes-detection", DemoReports.clean.with(), Wording.DETECTION)
    @Test fun one() = card("1-veto", DemoReports.oneVeto.with())
    @Test fun three() = card("3-vetoes", DemoReports.threeVetoes.with())
    @Test fun three_plain() = card("3-vetoes-detection", DemoReports.threeVetoes.with(), Wording.DETECTION)
    @Test fun forty() = card("40-vetoes", DemoReports.fortyVetoes.with())
    @Test fun doubts() = card("only-doubts", DemoReports.onlyDoubts.with())
    @Test fun doubts_plain() = card("only-doubts-detection", DemoReports.onlyDoubts.with(), Wording.DETECTION)
    @Test fun unknown() = card("unknown", DemoReports.unknown.with(date = null))
    @Test fun named() = card("name", DemoReports.oneVeto.with(name = "demo.apk"), shown = true)
    @Test fun longNamed() = card("name-long", DemoReports.onlyDoubts.with(name = longName), Wording.DETECTION, shown = true)
    @Test fun linked() = card(
        "link-long", DemoReports.threeVetoes.with(
            url = "https://paypal.com.secure-login.account-check.customer-support.example.com/a/very/long/path/that/does/not/end?user=me"
        ), shown = true
    )

    @Test
    fun largeText_leavesThePictureAlone() {
        fun pixels(): Bitmap = renderShareCard(app, shareCardOf(DemoReports.threeVetoes, Words(app.resources, Wording.VETO), null)).asAndroidBitmap()
        val normal = pixels()
        RuntimeEnvironment.setFontScale(2f)
        assertTrue(normal.sameAs(pixels()))
    }

    @Test
    fun links_canNeverBeTapped() {
        assertEquals("hxxps://example[.]com/a[.]php", defanged("https://example.com/a.php"))
        assertEquals("hxxp://1[.]2[.]3[.]4/", defanged(" HTTP://1.2.3.4/\n"))
        fun shown(url: String) = shareTargetOf(DemoReports.clean.with(url = url), "")!!.text
        assertEquals("hxxps://example[.]com/login", shown("https://me:secret@example.com/login?token=1.2#x"))
        assertEquals("example[.]com", shown("example.com"))
        // Bei einem überlangen Namen zählt das Ende: Dort steht, wem er gehört.
        assertTrue(shown("https://" + "paypal.com.".repeat(9) + "evil.example/x").endsWith(".]evil[.]example/x"))
        assertFalse(Regex("(?<!\\[)\\.").containsMatchIn(shown("https://" + "a.b/".repeat(40))))
    }

    @Test
    fun sharedText_defangsWhatIsFlagged() {
        val words = Words(app.resources, Wording.VETO)
        val url = "https://bad.example.com/x"
        assertTrue("hxxps://bad[.]example[.]com/x" in shareText(DemoReports.threeVetoes.with(url = url), words))
        assertFalse(url in shareText(DemoReports.onlyDoubts.with(url = url), words))
    }

    @Test
    fun target_prefersWhatWasScanned() {
        assertEquals(ShareTarget("Demo App", false), shareTargetOf(DemoReports.clean, "Demo App"))
        assertEquals(ShareTarget("demo.apk", false), shareTargetOf(DemoReports.clean, ""))
        // Eine Prüfsumme sagt niemandem etwas.
        assertNull(shareTargetOf(DemoReports.unknown, DemoReports.unknown.data.id))
    }

    @Test
    fun sheet_hidesTheNameUntilAsked() {
        show { ShareSheetContent(DemoReports.oneVeto, "", onShared = {}) }
        fun preview(text: String) = compose.onNodeWithContentDescription(text, substring = true)
        waitFor { preview("Preview: One veto").assertExists() }
        preview("demo.apk").assertDoesNotExist()
        compose.onNode(isToggleable()).assertIsOff()
        capture("share-sheet")
        compose.onNodeWithText("Show the name").performScrollTo().performClick()
        waitFor { preview("demo.apk").assertExists() }
    }

    private fun waitFor(check: () -> Unit) = compose.waitUntil(10_000) { runCatching(check).isSuccess }

    // ---- Datei und Rechte ----

    private val picture = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
    private val folder get() = File(app.cacheDir, "share_images")

    @Test
    fun picture_isReadableOnlyThroughThisOneGrant() {
        val uri = Uri.parse("content://${ShareImages.authority(app)}/images/a.png")
        val chooser = imageIntent(app, uri)
        val send = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(uri, IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java))
        assertEquals(uri, send.clipData!!.getItemAt(0).uri)
        assertEquals(1, send.clipData!!.itemCount)
        assertEquals(
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
            send.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION)
        )
        val provider = app.packageManager.getProviderInfo(
            android.content.ComponentName(app, "com.quantum_prof.vtscansuite.share.ShareImageProvider"), PackageManager.GET_META_DATA
        )
        assertFalse(provider.exported)
        assertEquals(ShareImages.authority(app), provider.authority)
    }

    @Test
    fun provider_reachesOnlyPictures() {
        // FileProvider vergleicht Pfade mit „/“, das geht in Robolectric unter Windows nicht.
        assumeTrue(File.separatorChar == '/')
        val uri = ShareImages.save(app, picture)
        assertEquals("content", uri.scheme)
        assertFalse(isForeignShare(uri, app.packageName))
        listOf(File(app.cacheDir, "scan_uploads/a.apk"), File(app.filesDir, "datastore/settings.preferences_pb"), File(app.cacheDir, "share_images/../x"))
            .forEach {
                assertThrows(it.path, IllegalArgumentException::class.java) {
                    FileProvider.getUriForFile(app, ShareImages.authority(app), it)
                }
            }
    }

    @Test
    fun oldPictures_areDeleted() {
        val now = System.currentTimeMillis()
        val first = ShareImages.write(app, picture, now)
        assertEquals(folder, first.parentFile)
        // Wer gerade noch einmal teilt, nimmt der ersten App das Bild nicht weg.
        ShareImages.write(app, picture, now + 1)
        assertTrue(first.exists())
        first.setLastModified(now - ShareImages.KEPT_MS - 1_000)
        ShareImages.deleteOld(app, now)
        assertFalse(first.exists())
        assertEquals(1, folder.listFiles()!!.size)
    }

    @Test
    fun ownFiles_areNeverTakenBack() {
        fun foreign(uri: String) = isForeignShare(Uri.parse(uri), app.packageName)
        assertFalse(foreign("content://${app.packageName}.share/images/x.png"))
        assertFalse(foreign("content://0@${app.packageName}.share/images/x.png"))
        assertFalse(foreign("content://${app.packageName}/x"))
        assertFalse(foreign("file:///data/data/${app.packageName}/files/x"))
        assertFalse(foreign("content:nothing"))
        assertTrue(foreign("content://com.android.providers.media.documents/document/1"))
        assertTrue(foreign("content://${app.packageName}er.files/1"))
    }
}
