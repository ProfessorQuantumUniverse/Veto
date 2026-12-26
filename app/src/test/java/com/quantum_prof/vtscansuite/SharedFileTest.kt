package com.quantum_prof.vtscansuite

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.remote.RateLimitException
import com.quantum_prof.vtscansuite.data.remote.VtHttpException
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import com.quantum_prof.vtscansuite.data.repository.SavedScansRepository
import com.quantum_prof.vtscansuite.data.security.ApiKeyCipher
import com.quantum_prof.vtscansuite.domain.repository.ProgressCallback
import com.quantum_prof.vtscansuite.domain.repository.VirusTotalRepository
import com.quantum_prof.vtscansuite.domain.usecase.HashFileUseCase
import com.quantum_prof.vtscansuite.scan.ScanManager
import com.quantum_prof.vtscansuite.scan.ScanState
import com.quantum_prof.vtscansuite.scan.UploadSubject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.io.InputStream

/** Dateien aus dem Teilen-Menü: Es wird immer gefragt, und Unlesbares bleibt ein ruhiger Fehler. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SharedFileTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val vt = FakeVirusTotal()
    private val prefs = PrefsRepository(app, ApiKeyCipher())
    private val manager = ScanManager(
        app, vt, HashFileUseCase(), prefs, SavedScansRepository(app, Json), ApiBudgetRepository(app)
    )
    private val uri = Uri.parse("content://other.app/file/1")

    @Before
    fun keyAndNoQuestions() = runBlocking {
        // Hier gibt es keinen Keystore, also liegt der Demo-Schlüssel dort, wo ihn alte Versionen hatten.
        @Suppress("UNCHECKED_CAST")
        val store = Class.forName("com.quantum_prof.vtscansuite.data.repository.PrefsRepositoryKt")
            .getDeclaredMethod("getDataStore", Context::class.java)
            .apply { isAccessible = true }
            .invoke(null, app) as DataStore<Preferences>
        store.edit { it[stringPreferencesKey("api_key")] = "demo" }
        prefs.setAskBeforeUpload(false)
    }

    private fun share(bytes: ByteArray) {
        shadowOf(app.contentResolver).registerInputStream(uri, bytes.inputStream())
        manager.scanUri(uri, isShared = true)
    }

    private fun settled(): ScanState = runBlocking {
        withTimeout(10_000) { manager.state.first { it !is ScanState.Running && it !is ScanState.Idle } }
    }

    @Test
    fun shared_asksEvenIfTheSettingIsOff() {
        share(byteArrayOf(1))
        assertEquals(UploadSubject.SHARED_FILE, (settled() as ScanState.UploadConsent).subject)
        assertEquals(0, vt.uploads)
        assertTrue(manager.isBusy)
        manager.declineUpload()
        runBlocking { withTimeout(10_000) { manager.state.first { it is ScanState.Idle } } }
        assertEquals(0, vt.uploads)
    }

    @Test
    fun picked_followsTheSetting() {
        shadowOf(app.contentResolver).registerInputStream(uri, byteArrayOf(1).inputStream())
        manager.scanUri(uri)
        assertTrue(settled() is ScanState.Success)
        assertEquals(1, vt.uploads)
    }

    @Test
    fun shared_failedLookup_neverUploads() {
        for (error in listOf(RateLimitException(), VtHttpException(500, "server"), IOException("offline"))) {
            vt.lookup = Result.failure(error)
            share(byteArrayOf(1))
            assertTrue("$error", settled() is ScanState.Error)
            assertEquals(0, vt.uploads)
            manager.acknowledge()
        }
    }

    @Test
    fun shared_known_isShownWithoutAsking() {
        vt.lookup = Result.success(DemoReports.threeVetoes)
        share(byteArrayOf(1))
        assertTrue(settled() is ScanState.Success)
        assertEquals(0, vt.uploads)
    }

    @Test
    fun empty_isSaidPlainly_andNeverLookedUp() {
        share(ByteArray(0))
        assertEquals(app.getString(R.string.file_empty), (settled() as ScanState.Error).message)
        assertEquals(0, vt.lookups)
    }

    @Test
    fun unreadable_isSaidPlainly_andLeavesNothingBehind() {
        shadowOf(app.contentResolver).registerInputStream(uri, object : InputStream() {
            private var sent = 0
            override fun read(): Int = if (sent++ < 10) 1 else throw SecurityException("no longer shared")
        })
        manager.scanUri(uri, isShared = true)
        assertEquals(app.getString(R.string.file_unreadable), (settled() as ScanState.Error).message)
        assertEquals(0, vt.lookups)
        assertTrue(File(app.cacheDir, "scan_uploads").listFiles().orEmpty().isEmpty())
    }

    @Test
    fun foreignNames_areReadable() {
        fun name(raw: String?) = ScanManager.readableFileName(raw)
        assertEquals("invoicefdp.apk", name("invoice\u202Efdp.apk"))
        assertEquals("b.apk", name("../a/\nb.apk"))
        assertEquals("file", name(null))
        assertEquals("file", name(" \n "))
        assertEquals("Größe 1 日本.pdf", name("Größe 1 日本.pdf"))
        val long = name("a".repeat(5_000) + ".apk")
        assertTrue(long.length <= 120 && long.endsWith(".apk"))
        assertFalse('\n' in long)
    }

    private class FakeVirusTotal : VirusTotalRepository {
        var lookup: Result<FileReportResponse> = Result.failure(VtHttpException(404, "not found"))
        var lookups = 0
        var uploads = 0

        override suspend fun getFileReport(apiKey: String, hash: String) = lookup.also { lookups++ }
        override suspend fun uploadFile(
            apiKey: String, file: File, knownHash: String?, onProgress: ProgressCallback
        ): Result<FileReportResponse> = Result.success(DemoReports.clean).also { uploads++ }

        override suspend fun getReport(apiKey: String, id: String, isUrl: Boolean) = error("not used")
        override suspend fun scanUrl(apiKey: String, url: String, onProgress: ProgressCallback) = error("not used")
        override suspend fun getComments(apiKey: String, id: String, isUrl: Boolean, limit: Int) = error("not used")
        override suspend fun getDomainReport(apiKey: String, domain: String) = error("not used")
        override suspend fun getDailyQuota(apiKey: String) = error("not used")
    }
}
