// ui/results/DomainInfo.kt
package com.quantum_prof.vtscansuite.ui.results

import com.quantum_prof.vtscansuite.data.model.DomainAttributes
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Stand der Domain-Prüfung zu einem Link-Bericht. */
sealed interface DomainInfo {
    val domain: String

    data class Loading(override val domain: String) : DomainInfo
    data class Ready(override val domain: String, val attributes: DomainAttributes) : DomainInfo

    /** [notFound]: VirusTotal kennt die Domain nicht (404), das ist kein Fehler. */
    data class Unavailable(override val domain: String, val notFound: Boolean) : DomainInfo

    companion object {
        /**
         * Host eines gescannten Links, für den sich ein Domain-Bericht lohnt. Null für
         * unlesbare URLs und für IP-Adressen (die haben einen eigenen Endpunkt).
         */
        fun hostOf(url: String?): String? {
            if (url.isNullOrBlank()) return null
            val withScheme = if ("://" in url) url else "http://$url"
            val host = withScheme.toHttpUrlOrNull()?.host?.lowercase() ?: return null
            val isIp = host.contains(':') || host.matches(Regex("""\d{1,3}(\.\d{1,3}){3}"""))
            return host.takeUnless { isIp || '.' !in it }
        }
    }
}
