// security/BuildIntegrity.kt
package com.quantum_prof.vtscansuite.security

import android.content.Context
import android.content.pm.PackageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Prüft, ob diese Installation mit dem Schlüssel des Entwicklers signiert ist.
 *
 * Hintergrund: Veto ist Open Source, also kann jeder die App neu bauen, Code hinzufügen
 * und sie unter gleichem Namen und Paketnamen verteilen (so geschehen im Dezember 2026).
 * Ein gezielter Angreifer baut diese Prüfung einfach wieder aus. Wer aber nur Code
 * hinzufügt, liefert sie mit, und die App warnt ihre Nutzer dann selbst.
 *
 * Die Prüfung liest nur das eigene Paket aus dem PackageManager und hasht ein
 * Zertifikat von ~1 KB. Das dauert wenige Millisekunden und läuft nicht auf dem Main-Thread.
 */
@Singleton
class BuildIntegrity @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /** Ergebnis der Prüfung. [signerSha256] ist für die Anzeige gedacht ("Unbekannter Schlüssel ..."). */
    data class Result(val official: Boolean, val signerSha256: String?)

    /** Blockierend; aus einer Coroutine auf Dispatchers.Default/IO aufrufen. */
    fun check(): Result {
        val digests = runCatching { signerDigests() }.getOrDefault(emptyList())
        val installer = runCatching { installerPackage() }.getOrNull()
        return Result(
            official = isOfficial(digests, installer),
            signerSha256 = digests.firstOrNull()
        )
    }

    private fun signerDigests(): List<String> {
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_SIGNING_CERTIFICATES
        )
        val signing = info.signingInfo ?: return emptyList()
        // Bei Schlüsselrotation (APK Signature Scheme v3) enthält die History auch den
        // ursprünglichen Schlüssel; mit mehreren Signern gibt es keine History.
        val certs = if (signing.hasMultipleSigners()) {
            signing.apkContentsSigners
        } else {
            signing.signingCertificateHistory
        }
        return certs.orEmpty().map { sha256Hex(it.toByteArray()) }
    }

    private fun installerPackage(): String? =
        context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName

    companion object {
        /**
         * SHA-256 der Signaturzertifikate offizieller Builds, klein und ohne Doppelpunkte.
         * Muss zu SECURITY.md und zu AllowedAPKSigningKeys in den F-Droid-Metadaten passen.
         */
        val OFFICIAL_SIGNERS: Set<String> = setOf(
            // GitHub Releases und F-Droid (reproduzierbarer Build, gleicher Schlüssel)
            "a15a5319480a98da0e3ab71d3d8d684aa3a28e168d2d15637a803cba61392df8",
            // TODO: App-Signaturschlüssel aus der Play Console (Testen und veröffentlichen →
            //  App-Integrität → App-Signatur) ergänzen, falls er von dem oben abweicht.
        )

        /**
         * Google Play prüft selbst, was es installiert. Installationen über Play gelten
         * deshalb als offiziell, auch solange der Play-Schlüssel oben noch fehlt.
         */
        private const val PLAY_STORE = "com.android.vending"

        /** Reine Logik, ohne Android-Abhängigkeiten, damit sie im Unit-Test prüfbar ist. */
        fun isOfficial(
            signerDigests: List<String>,
            installer: String?,
            official: Set<String> = OFFICIAL_SIGNERS
        ): Boolean =
            signerDigests.any { it.lowercase() in official } || installer == PLAY_STORE

        fun sha256Hex(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it) }

        /** "a15a53..." -> "A1:5A:53:..." wie in SECURITY.md. */
        fun formatFingerprint(hex: String): String =
            hex.uppercase().chunked(2).joinToString(":")
    }
}
