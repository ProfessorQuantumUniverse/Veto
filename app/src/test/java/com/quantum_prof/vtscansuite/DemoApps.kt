package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.AppScanOutcome
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import java.io.File

/** Erfundene Apps und Prüfergebnisse. */
object DemoApps {
    fun apps(count: Int): List<InstalledApp> = List(count) { i ->
        InstalledApp("App ${i.toString().padStart(3, '0')}", "demo.app$i", File("demo$i.apk"), versionCode = 1, apkSize = 1)
    }

    fun record(
        app: InstalledApp,
        malicious: Int = 0,
        suspicious: Int = 0,
        total: Int = 67,
        outcome: AppScanOutcome = AppScanOutcome.KNOWN,
        versionCode: Long = app.versionCode
    ) = AppScanRecord(
        app.packageName, "hash", versionCode, app.apkSize, checkedAt = 0, outcome = outcome,
        malicious = malicious, suspicious = suspicious, total = total
    )

    /** Die ersten [checked] Apps sind geprüft, einige davon unbekannt oder mit Veto. */
    fun records(
        apps: List<InstalledApp>, checked: Int, unknown: Set<Int> = emptySet(), vetoes: Set<Int> = emptySet()
    ): Map<String, AppScanRecord> = apps.take(checked).mapIndexed { i, app ->
        app.packageName to when (i) {
            in unknown -> record(app, total = 0, outcome = AppScanOutcome.UNKNOWN)
            in vetoes -> record(app, malicious = 2)
            else -> record(app)
        }
    }.toMap()
}
