package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.AppScanOutcome
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
import com.quantum_prof.vtscansuite.ui.components.votering.lettersOf
import java.io.File

/** Erfundene Apps und Prüfergebnisse. */
object DemoApps {
    fun apps(count: Int): List<InstalledApp> = List(count) { i ->
        InstalledApp("App ${i.toString().padStart(3, '0')}", "demo.app$i", File("demo$i.apk"), versionName = "1.13.$i", versionCode = 1, apkSize = 1)
    }

    fun record(
        app: InstalledApp,
        malicious: Int = 0,
        suspicious: Int = 0,
        total: Int = 67,
        outcome: AppScanOutcome = AppScanOutcome.KNOWN,
        versionCode: Long = app.versionCode
    ) = AppScanRecord(
        app.packageName, "hash", versionCode, app.apkSize, checkedAt = System.currentTimeMillis() - 3 * 3_600_000L, outcome = outcome,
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

    /** Von allem etwas: Vetos, Verdacht, unbekannt, ohne Fund und noch nicht geprüft. */
    fun mixed(apps: List<InstalledApp>): Map<String, AppScanRecord> {
        fun votesOf(report: FileReportResponse) = report.data.attributes.let { a ->
            lettersOf(ballotsOf(a.lastAnalysisResults.values, a.lastAnalysisStats))
        }
        return records(apps, checked = 41, unknown = setOf(4, 17, 30)) + listOf(
            record(apps[1], malicious = 3, suspicious = 1).copy(votes = votesOf(DemoReports.threeVetoes)),
            record(apps[12], malicious = 1).copy(votes = votesOf(DemoReports.oneVeto)),
            record(apps[6], suspicious = 2).copy(votes = votesOf(DemoReports.onlyDoubts))
        ).associateBy { it.packageName }
    }
}
