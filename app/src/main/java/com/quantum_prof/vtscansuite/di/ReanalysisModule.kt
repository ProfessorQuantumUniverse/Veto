// di/ReanalysisModule.kt
package com.quantum_prof.vtscansuite.di

import com.quantum_prof.vtscansuite.data.remote.VTScanApiService
import com.quantum_prof.vtscansuite.data.remote.VtReanalysisApi
import com.quantum_prof.vtscansuite.domain.repository.VirusTotalRepository
import com.quantum_prof.vtscansuite.scan.ReanalysisBackend
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Erneute Analyse. Nutzt den OkHttpClient aus [NetworkModule] unverändert: dieselbe
 * Schlüsselsperre ([com.quantum_prof.vtscansuite.data.remote.VtApiKeyGuard]), derselbe
 * Anfragezähler, dasselbe Debug-Logging mit geschwärztem Schlüssel.
 */
@Module
@InstallIn(SingletonComponent::class)
object ReanalysisModule {

    @Provides
    @Singleton
    fun provideVtReanalysisApi(okHttpClient: OkHttpClient, json: Json): VtReanalysisApi =
        Retrofit.Builder()
            .baseUrl(VT_API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(VtReanalysisApi::class.java)

    @Provides
    @Singleton
    fun provideReanalysisBackend(
        reanalysis: VtReanalysisApi,
        api: VTScanApiService,
        repository: VirusTotalRepository
    ): ReanalysisBackend = object : ReanalysisBackend {
        override suspend fun request(apiKey: String, id: String, isUrl: Boolean) =
            if (isUrl) reanalysis.reanalyzeUrl(apiKey, id) else reanalysis.reanalyzeFile(apiKey, id)

        override suspend fun analysisStatus(apiKey: String, analysisId: String) =
            api.getAnalysisReport(apiKey, analysisId)

        // Der Bericht kommt über das Repository und damit über dessen eigene Budget-Reservierung.
        override suspend fun freshReport(apiKey: String, id: String, isUrl: Boolean) =
            repository.getReport(apiKey, id, isUrl)
    }

    /** Wie in [NetworkModule]; dort steht der Wert fest im Code. */
    private const val VT_API_BASE_URL = "https://www.virustotal.com/api/v3/"
}
