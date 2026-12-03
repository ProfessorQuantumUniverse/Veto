// data/remote/VtReanalysisApi.kt
package com.quantum_prof.vtscansuite.data.remote

import com.quantum_prof.vtscansuite.data.model.FileUploadResponse
import retrofit2.Response
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Die zwei dokumentierten Endpunkte der VirusTotal-API v3 für eine erneute Analyse
 * ("Reanalyze" auf der Webseite). Beide liefern nur eine Analyse-ID, kein Ergebnis; das
 * Ergebnis kommt später über `GET /analyses/{id}` ([VTScanApiService.getAnalysisReport]).
 *
 * - https://docs.virustotal.com/reference/files-analyse
 * - https://docs.virustotal.com/reference/urls-analyse
 *
 * Eigene Schnittstelle statt einer Ergänzung von [VTScanApiService], damit die bestehende
 * Anbindung unverändert bleibt. Sie wird mit demselben OkHttpClient gebaut (siehe
 * `ReanalysisModule`), also mit [VtApiKeyGuard] und Anfragezähler.
 */
interface VtReanalysisApi {

    /** [id]: SHA-256, SHA-1 oder MD5 einer Datei, die VirusTotal schon kennt. */
    @POST("files/{id}/analyse")
    suspend fun reanalyzeFile(
        @Header("x-apikey") apiKey: String,
        @Path("id") id: String
    ): Response<FileUploadResponse>

    /** [id]: die URL-Kennung, wie sie VirusTotal als `data.id` des URL-Berichts liefert. */
    @POST("urls/{id}/analyse")
    suspend fun reanalyzeUrl(
        @Header("x-apikey") apiKey: String,
        @Path("id") id: String
    ): Response<FileUploadResponse>
}
