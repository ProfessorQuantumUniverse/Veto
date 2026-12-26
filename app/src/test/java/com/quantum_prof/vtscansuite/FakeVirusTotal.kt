package com.quantum_prof.vtscansuite

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quantum_prof.vtscansuite.data.model.CommentData
import com.quantum_prof.vtscansuite.data.model.DomainAttributes
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.remote.VtHttpException
import com.quantum_prof.vtscansuite.domain.repository.DailyQuota
import com.quantum_prof.vtscansuite.domain.repository.ProgressCallback
import com.quantum_prof.vtscansuite.domain.repository.VirusTotalRepository
import java.io.File
import java.io.IOException

/** VirusTotal ohne Netz. [lookup] beantwortet jede Frage nach einem Bericht. */
class FakeVirusTotal : VirusTotalRepository {
    var lookup: Result<FileReportResponse> = Result.failure(VtHttpException(404, "not found"))

    /** Läuft vor jeder Antwort, etwa um sie aufzuhalten. */
    var beforeAnswer: suspend () -> Unit = {}

    @Volatile
    var lookups = 0

    @Volatile
    var uploads = 0

    override suspend fun getFileReport(apiKey: String, hash: String): Result<FileReportResponse> {
        lookups++
        beforeAnswer()
        return lookup
    }

    override suspend fun getReport(apiKey: String, id: String, isUrl: Boolean) = getFileReport(apiKey, id)

    override suspend fun uploadFile(
        apiKey: String, file: File, knownHash: String?, onProgress: ProgressCallback
    ): Result<FileReportResponse> = Result.success(DemoReports.clean).also { uploads++ }

    override suspend fun scanUrl(apiKey: String, url: String, onProgress: ProgressCallback) = getFileReport(apiKey, url)

    override suspend fun getComments(apiKey: String, id: String, isUrl: Boolean, limit: Int) = offline<List<CommentData>>()
    override suspend fun getDomainReport(apiKey: String, domain: String) = offline<DomainAttributes>()
    override suspend fun getDailyQuota(apiKey: String) = offline<DailyQuota?>()

    private fun <T> offline() = Result.failure<T>(IOException("offline"))
}

/** Einer der Speicher der App, so wie er auf dem Gerät liegt. [owner] ist die Datei, die ihn anlegt. */
@Suppress("UNCHECKED_CAST")
fun Context.store(owner: String, getter: String): DataStore<Preferences> =
    Class.forName("com.quantum_prof.vtscansuite.data.repository.${owner}Kt")
        .getDeclaredMethod(getter, Context::class.java)
        .apply { isAccessible = true }
        .invoke(null, this) as DataStore<Preferences>

/** Hier gibt es keinen Keystore, also liegt der Demo-Schlüssel dort, wo ihn alte Versionen hatten. */
suspend fun Context.saveDemoKey() {
    store("PrefsRepository", "getDataStore").edit { it[stringPreferencesKey("api_key")] = "demo" }
}
