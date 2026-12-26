package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.AnalysisStats
import com.quantum_prof.vtscansuite.data.model.EngineResult
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.PopularThreatClassification
import com.quantum_prof.vtscansuite.data.model.ReportAttributes
import com.quantum_prof.vtscansuite.data.model.ReportData

/** Erfundene Berichte für Tests und Screenshots. Die Engine-Namen gibt es, die Urteile nicht. */
object DemoReports {
    private val engines = listOf(
        "Acronis", "AhnLab-V3", "Alibaba", "AliCloud", "ALYac", "Antiy-AVL", "APEX", "Arcabit",
        "Arctic Wolf", "Avast", "AVG", "Avira", "Baidu", "BitDefender", "BitDefenderFalx", "Bkav",
        "CAT-QuickHeal", "ClamAV", "CMC", "CrowdStrike", "CTX", "Cylance", "Cynet", "DeepInstinct",
        "DrWeb", "Elastic", "Emsisoft", "eScan", "ESET-NOD32", "Fortinet", "GData", "Google",
        "Gridinsoft", "Huorong", "Ikarus", "Jiangmin", "K7AntiVirus", "K7GW", "Kaspersky", "Kingsoft",
        "Lionic", "Malwarebytes", "MaxSecure", "McAfee", "Microsoft", "NANO-Antivirus", "Palo Alto",
        "Panda", "QuickHeal", "Rising", "Sangfor", "SecureAge", "SentinelOne", "Skyhigh", "Sophos",
        "SUPERAntiSpyware", "Symantec", "TACHYON", "Tencent", "Trapmine", "Trellix", "TrendMicro",
        "TrendMicro-HouseCall", "Trustlook", "Varist", "VBA32", "VIPRE", "VirIT", "ViRobot", "Webroot",
        "Xcitium", "Zillya"
    )

    val clean = report(abstained = 5)
    val oneVeto = report(vetoes = 1, abstained = 5)
    val threeVetoes = report(vetoes = 3, doubts = 1, abstained = 5)
    val fortyVetoes = report(vetoes = 40, doubts = 2, abstained = 5, threat = "trojan.androidos/hiddad")
    val onlyDoubts = report(doubts = 2, abstained = 5)
    val manyAbstentions = report(vetoes = 1, abstained = 44)
    val unknown = FileReportResponse(ReportData("0".repeat(64), "file", ReportAttributes()))

    val all = mapOf(
        "0-vetoes" to clean,
        "1-veto" to oneVeto,
        "3-vetoes" to threeVetoes,
        "40-vetoes" to fortyVetoes,
        "only-doubts" to onlyDoubts,
        "many-abstentions" to manyAbstentions,
        "unknown" to unknown
    )

    fun report(vetoes: Int = 0, doubts: Int = 0, abstained: Int = 0, threat: String? = null): FileReportResponse {
        // Über das Alphabet verstreut wie in echten Berichten, aber jedes Mal gleich.
        val order = engines.indices.sortedBy { (it * 29 + 11) % engines.size }
        val category = order.withIndex().associate { (rank, engine) ->
            engine to when {
                rank < vetoes -> "malicious"
                rank < vetoes + doubts -> "suspicious"
                rank < vetoes + doubts + abstained -> if (rank % 5 == 0) "timeout" else "type-unsupported"
                rank % 7 == 0 -> "harmless"
                else -> "undetected"
            }
        }
        val results = engines.mapIndexed { i, name ->
            val c = category.getValue(i)
            name to EngineResult(
                engineName = name,
                category = c,
                result = when (c) {
                    "malicious" -> "Android.Riskware.Demo"
                    "suspicious" -> "Heuristic.Demo"
                    else -> null
                }
            )
        }.toMap()
        fun count(c: String) = category.values.count { it == c }
        return FileReportResponse(
            ReportData(
                id = "d".repeat(64),
                type = "file",
                attributes = ReportAttributes(
                    lastAnalysisStats = AnalysisStats(
                        harmless = count("harmless"),
                        malicious = count("malicious"),
                        suspicious = count("suspicious"),
                        undetected = count("undetected"),
                        typeUnsupported = count("type-unsupported"),
                        timeout = count("timeout")
                    ),
                    lastAnalysisResults = results,
                    meaningfulName = "demo.apk",
                    size = 18_400_000,
                    typeDescription = "Android",
                    popularThreatClassification = threat?.let { PopularThreatClassification(suggestedThreatLabel = it) }
                )
            )
        )
    }
}
