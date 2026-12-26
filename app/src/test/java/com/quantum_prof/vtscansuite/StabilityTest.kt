package com.quantum_prof.vtscansuite

import android.app.Application
import android.content.pm.PackageInfo
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.savedScanFrom
import com.quantum_prof.vtscansuite.data.remote.NoConnectionException
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.data.repository.AppScanCacheRepository
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import com.quantum_prof.vtscansuite.data.repository.SavedScansRepository
import com.quantum_prof.vtscansuite.data.security.ApiKeyCipher
import com.quantum_prof.vtscansuite.domain.usecase.AppIconLoader
import com.quantum_prof.vtscansuite.domain.usecase.ExtractApkUseCase
import com.quantum_prof.vtscansuite.domain.usecase.HashFileUseCase
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.scan.AppCheckManager
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.scan.Refresh
import com.quantum_prof.vtscansuite.scan.ScanManager
import com.quantum_prof.vtscansuite.scan.ScanState
import com.quantum_prof.vtscansuite.scan.StopReason
import com.quantum_prof.vtscansuite.security.BuildIntegrity
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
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
import java.io.InputStream
import java.net.UnknownHostException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Abbrechen, schnell weitertippen, kein Netz: Nichts davon darf etwas Falsches hinterlassen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class StabilityTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val vt = FakeVirusTotal()
    private val prefs = PrefsRepository(app, ApiKeyCipher())
    private val saved = SavedScansRepository(app, Json)
    private val cache = AppScanCacheRepository(app, Json)
    private val budget = ApiBudgetRepository(app)
    private val copies = File(app.cacheDir, "scan_uploads")
    private val scans by lazy { ScanManager(app, vt, HashFileUseCase(), prefs, saved, budget) }
    private val checks = AppCheckManager(app, vt, HashFileUseCase(), prefs, cache, budget).apply { pauseMs = 1 }

    @Before
    fun prepare() = runBlocking {
        app.saveDemoKey()
        saved.savedScans.first().forEach { saved.remove(it.id) }
        cache.retainOnly(emptySet())
    }

    private fun <T> Flow<T>.await(what: (T) -> Boolean): T = runBlocking { withTimeout(10_000) { first(what) } }

    private fun eventually(what: suspend () -> Boolean) = runBlocking {
        withTimeout(10_000) {
            while (!what()) {
                shadowOf(Looper.getMainLooper()).idle()
                delay(10)
            }
        }
    }

    private fun installed(name: String) = InstalledApp(
        name = name, packageName = "demo.$name", versionCode = 1, apkSize = 3,
        apkFile = File(app.cacheDir, "$name.apk").apply { writeBytes(name.toByteArray()) }
    )

    @Test
    fun deletedWhileRefreshing_staysDeleted() = runBlocking {
        val answer = CompletableDeferred<Unit>()
        vt.lookup = Result.success(DemoReports.threeVetoes)
        vt.beforeAnswer = { answer.await() }
        val scan = savedScanFrom(DemoReports.clean, labelOverride = "sample")
        saved.toggle(scan)

        scans.openSaved(scan)
        eventually { vt.lookups == 1 }
        saved.remove(scan.id)
        answer.complete(Unit)

        scans.state.await { it is ScanState.Success && it.refresh == Refresh.DONE }
        assertTrue(saved.savedScans.first().isEmpty())
    }

    @Test
    fun refreshed_replacesTheReport_andKeepsItsPlace() = runBlocking {
        vt.lookup = Result.success(DemoReports.threeVetoes)
        val scan = savedScanFrom(DemoReports.clean, labelOverride = "sample")
        saved.toggle(scan)
        saved.toggle(scan.copy(id = "other"))
        scans.openSaved(scan)
        scans.state.await { it is ScanState.Success && it.refresh == Refresh.DONE }
        val after = saved.savedScans.first()
        assertEquals(listOf("other", scan.id), after.map { it.id })
        assertEquals(3, after[1].report.data.attributes.lastAnalysisStats.malicious)
    }

    /** Beide Dateien heißen gleich. Früher räumte die abgebrochene die Kopie der neuen weg. */
    @Test
    fun cancelledCopy_neverTouchesTheNextFile() {
        val first = Uri.parse("content://a.app/x/same.apk")
        val second = Uri.parse("content://b.app/y/same.apk")
        val started = CountDownLatch(1)
        val stuck = CountDownLatch(1)
        shadowOf(app.contentResolver).registerInputStream(first, object : InputStream() {
            override fun read() = 1
            override fun read(b: ByteArray): Int {
                started.countDown()
                stuck.await(10, TimeUnit.SECONDS)
                return b.size
            }
        })
        shadowOf(app.contentResolver).registerInputStream(second, byteArrayOf(1, 2, 3).inputStream())

        scans.scanUri(first, isShared = true)
        assertTrue(started.await(10, TimeUnit.SECONDS))
        scans.cancel()
        scans.scanUri(second, isShared = true)
        val question = scans.state.await { it is ScanState.UploadConsent } as ScanState.UploadConsent
        assertEquals(3L, question.sizeBytes)
        assertEquals(2, copies.listFiles()!!.size)

        // Die alte Kopie endet sofort, obwohl die Quelle nie aufhören würde.
        stuck.countDown()
        eventually { copies.listFiles()!!.size == 1 }
        assertEquals(3L, copies.walk().single { it.isFile }.length())
        assertEquals(question, scans.state.value)

        scans.confirmUpload()
        assertTrue(scans.state.await { it is ScanState.Success || it is ScanState.Error } is ScanState.Success)
        eventually { copies.listFiles()!!.isEmpty() }
    }

    @Test
    fun leftovers_areGoneAfterTheNextStart() {
        File(copies, "old").mkdirs()
        File(copies, "old/half.apk").writeBytes(ByteArray(10))
        File(copies, "from-3.1.apk").writeBytes(ByteArray(10))
        shadowOf(app.contentResolver).registerInputStream(Uri.parse("content://a.app/1"), byteArrayOf(1).inputStream())
        // Der Scan beginnt sofort nach dem Start, seine eigene Datei bleibt.
        scans.scanUri(Uri.parse("content://a.app/1"), isShared = true)
        scans.state.await { it is ScanState.UploadConsent }
        assertEquals(1, copies.walk().count { it.isFile })
        scans.declineUpload()
        eventually { copies.listFiles()!!.isEmpty() }
    }

    @Test
    fun secondTap_changesNothingAboutTheRunningScan() {
        val answer = CompletableDeferred<Unit>()
        vt.beforeAnswer = { answer.await() }
        vt.lookup = Result.failure(UnknownHostException())
        scans.scanUrl("https://first.example")
        repeat(3) { scans.scanUrl("https://second.example") }
        scans.openSaved(savedScanFrom(DemoReports.clean))
        answer.complete(Unit)
        val error = scans.state.await { it is ScanState.Error } as ScanState.Error
        assertEquals("https://first.example", error.label)
        assertEquals(1, vt.lookups)
        // Der neue Versuch gilt dem Link, der gescheitert ist.
        scans.retry()
        assertEquals("https://first.example", (scans.state.value as ScanState.Running).label)
    }

    /** Eine App antippen, während im Hintergrund eine andere geprüft wird. */
    @Test
    fun result_isNeverFiledUnderAnotherApp() {
        val (first, second) = installed("first") to installed("second")
        for (it in listOf(first, second)) shadowOf(app.packageManager).installPackage(
            PackageInfo().apply { packageName = it.packageName }
        )
        val vm = DashboardViewModel(
            scans, checks, cache, budget, ExtractApkUseCase(app), AppIconLoader(app), prefs, saved, BuildIntegrity(app), vt
        )
        val answer = CompletableDeferred<Unit>()
        vt.beforeAnswer = { answer.await() }
        vt.lookup = Result.success(
            DemoReports.threeVetoes.let { it.copy(it.data.copy(attributes = it.data.attributes.copy(sha256 = "a"))) }
        )
        assertTrue(vm.scanApp(first))
        assertFalse(vm.scanApp(second))
        assertFalse(vm.scanUrl("https://example.com"))
        answer.complete(Unit)
        eventually { cache.records.first().isNotEmpty() }
        assertEquals(setOf(first.packageName), runBlocking { cache.records.first().keys })
    }

    @Test
    fun cancelledRun_staysCancelled_evenIfAnAnswerStillArrives() {
        val answer = CompletableDeferred<Unit>()
        vt.beforeAnswer = { withContext(NonCancellable) { answer.await() } }
        vt.lookup = Result.success(DemoReports.clean)
        checks.checkAll(listOf(installed("a"), installed("b")))
        eventually { vt.lookups == 1 }
        checks.cancel()
        val cancelled = checks.state.value as BulkCheckState.Finished
        assertEquals(StopReason.CANCELLED, cancelled.reason)
        answer.complete(Unit)
        runBlocking { delay(300) }
        assertEquals(cancelled, checks.state.value)
        assertEquals(1, vt.lookups)
    }

    @Test
    fun stoppingNothing_saysNothing() {
        checks.cancel()
        assertEquals(BulkCheckState.Idle, checks.state.value)
    }

    @Test
    fun withoutConnection_theRunEndsSoon_andKeepsTheAppsOpen() {
        vt.lookup = Result.failure(NoConnectionException(UnknownHostException()))
        checks.checkAll(List(10) { installed("app$it") })
        val end = checks.state.await { it is BulkCheckState.Finished } as BulkCheckState.Finished
        assertEquals(StopReason.NO_CONNECTION, end.reason)
        assertEquals(3, vt.lookups)
        assertEquals(10, end.remainingApps)
        assertEquals(0, end.checked + end.failed)
        assertTrue(runBlocking { cache.records.first().isEmpty() })
    }

    @Test
    fun aShortDropout_doesNotEndTheRun() {
        val answers = ArrayDeque(listOf(false, false, true, false, false, true))
        vt.beforeAnswer = {
            vt.lookup = if (answers.removeFirst()) Result.success(DemoReports.clean)
            else Result.failure<FileReportResponse>(NoConnectionException(UnknownHostException()))
        }
        checks.checkAll(List(6) { installed("app$it") })
        val end = checks.state.await { it is BulkCheckState.Finished } as BulkCheckState.Finished
        assertEquals(StopReason.COMPLETED, end.reason)
        assertEquals(2 to 4, end.checked to end.failed)
    }

    @Test
    fun displayName_survivesABrokenProvider() {
        assertEquals("file 1.pdf", ScanManager.displayName(app, Uri.parse("content://gone.app/x%2Ffile%201.pdf")))
        assertEquals("file", ScanManager.displayName(app, Uri.parse("content://gone.app")))
    }
}
