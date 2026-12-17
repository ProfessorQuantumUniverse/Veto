// domain/repository/VirusTotalRepository.kt
package com.quantum_prof.vtscansuite.domain.repository

import com.quantum_prof.vtscansuite.data.model.CommentData
import com.quantum_prof.vtscansuite.data.model.DomainAttributes
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import java.io.File

/** Phasen eines Scan-Vorgangs – treiben die Fortschrittsanzeige in der UI. */
enum class ScanPhase {
    CHECKING,    // Bekannten Hash/URL abfragen
    UPLOADING,   // Datei wird hochgeladen (determinierter Fortschritt)
    SUBMITTING,  // URL wird eingereicht
    ANALYZING,   // VirusTotal analysiert
    FETCHING     // Endgültigen Bericht abrufen
}

/** progress == null bedeutet "unbestimmt". */
typealias ProgressCallback = (phase: ScanPhase, progress: Float?) -> Unit

interface VirusTotalRepository {
    suspend fun getFileReport(apiKey: String, hash: String): Result<FileReportResponse>

    /** Lädt einen vorhandenen Bericht (Datei oder URL) anhand seiner ID neu. */
    suspend fun getReport(apiKey: String, id: String, isUrl: Boolean): Result<FileReportResponse>

    /**
     * [knownHash] spart das zweite vollständige Lesen der Datei: der Aufrufer hat den
     * SHA-256 für den Lookup meist schon berechnet.
     */
    suspend fun uploadFile(
        apiKey: String,
        file: File,
        knownHash: String? = null,
        onProgress: ProgressCallback = { _, _ -> }
    ): Result<FileReportResponse>

    suspend fun scanUrl(
        apiKey: String,
        url: String,
        onProgress: ProgressCallback = { _, _ -> }
    ): Result<FileReportResponse>

    /** Neueste Community-Kommentare zu einer Datei oder einem Link. */
    suspend fun getComments(apiKey: String, id: String, isUrl: Boolean, limit: Int = 10): Result<List<CommentData>>

    /** Domain-Bericht für den Host eines gescannten Links. */
    suspend fun getDomainReport(apiKey: String, domain: String): Result<DomainAttributes>

    /** Tageskontingent laut VirusTotal, null wenn die Antwort keines enthält. */
    suspend fun getDailyQuota(apiKey: String): Result<DailyQuota?>
}

/** Tageskontingent, so wie VirusTotal es selbst zählt. */
data class DailyQuota(val used: Int, val allowed: Int)
