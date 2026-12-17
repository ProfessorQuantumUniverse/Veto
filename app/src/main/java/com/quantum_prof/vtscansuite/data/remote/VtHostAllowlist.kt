// data/remote/VtHostAllowlist.kt
package com.quantum_prof.vtscansuite.data.remote

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Veto spricht mit genau einem Dienst: VirusTotal. Dieser Network-Interceptor lässt
 * deshalb keine einzige Anfrage an einen anderen Host hinaus, auch nicht über Redirects.
 *
 * Ergänzt [VtApiKeyGuard], der nur Anfragen mit API-Schlüssel prüft. Zusammen mit der
 * Network Security Config (Pinning, kein Klartext) und dem Host-Wächter in der CI fällt
 * so jede Änderung auf, die die App mit einem weiteren Server sprechen lassen will.
 */
class VtHostAllowlist : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val url = chain.request().url
        if (!VtApiKeyGuard.isVirusTotalHttps(url)) {
            // Ohne URL im Text: die Meldung landet in der UI.
            throw IOException("Blocked: Veto only connects to virustotal.com over HTTPS.")
        }
        return chain.proceed(chain.request())
    }
}
