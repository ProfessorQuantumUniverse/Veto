package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.security.BuildIntegrity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildIntegrityTest {

    private val official = "a15a5319480a98da0e3ab71d3d8d684aa3a28e168d2d15637a803cba61392df8"

    /** Zertifikat der veränderten Kopie vom Dezember 2026 (generischer Debug-Schlüssel). */
    private val repackDebugKey = "2f83f91d4ee2fcd9297420c46646a71ecaaedd21d751d972f5e05628feebb5ce"

    @Test
    fun officialKeyIsAccepted() {
        assertTrue(BuildIntegrity.isOfficial(listOf(official), installer = null))
    }

    @Test
    fun uppercaseDigestIsAccepted() {
        assertTrue(BuildIntegrity.isOfficial(listOf(official.uppercase()), installer = null))
    }

    @Test
    fun rotatedKeyHistoryContainingOfficialKeyIsAccepted() {
        assertTrue(BuildIntegrity.isOfficial(listOf(official, "00".repeat(32)), installer = null))
    }

    @Test
    fun repackagedCopyIsRejected() {
        assertFalse(BuildIntegrity.isOfficial(listOf(repackDebugKey), installer = "com.google.android.packageinstaller"))
    }

    @Test
    fun missingSignerIsRejected() {
        assertFalse(BuildIntegrity.isOfficial(emptyList(), installer = null))
    }

    @Test
    fun playInstallIsAcceptedEvenWithUnknownPlayKey() {
        assertTrue(BuildIntegrity.isOfficial(listOf("11".repeat(32)), installer = "com.android.vending"))
    }

    @Test
    fun playSigningKeyIsAcceptedWithoutPlayInstaller() {
        // Etwa eine aus dem Play Store gezogene APK, die per Dateimanager installiert wurde.
        val play = "720912f56d1a3f14140bb898caa887de1b90000a1ec6c35565a24d6fc7c0f665"
        assertTrue(BuildIntegrity.isOfficial(listOf(play), installer = null))
    }

    @Test
    fun officialSetMatchesSecurityDoc() {
        assertTrue(official in BuildIntegrity.OFFICIAL_SIGNERS)
    }

    @Test
    fun fingerprintIsFormattedLikeSecurityDoc() {
        assertEquals(
            "A1:5A:53:19:48:0A:98:DA:0E:3A:B7:1D:3D:8D:68:4A:A3:A2:8E:16:8D:2D:15:63:7A:80:3C:BA:61:39:2D:F8",
            BuildIntegrity.formatFingerprint(official)
        )
    }

    @Test
    fun sha256HexMatchesKnownVector() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            BuildIntegrity.sha256Hex(ByteArray(0))
        )
    }
}
