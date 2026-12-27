package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.AnalysisStats
import com.quantum_prof.vtscansuite.data.model.AndroguardInfo
import com.quantum_prof.vtscansuite.data.model.EngineResult
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.PopularThreatClassification
import com.quantum_prof.vtscansuite.data.model.ReportAttributes
import com.quantum_prof.vtscansuite.data.model.ReportData
import com.quantum_prof.vtscansuite.data.model.SandboxVerdict
import com.quantum_prof.vtscansuite.data.model.ThreatCount
import com.quantum_prof.vtscansuite.data.model.TridResult
import com.quantum_prof.vtscansuite.data.model.Votes
import com.quantum_prof.vtscansuite.data.model.YaraResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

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

    private const val DAY = 86_400L
    private const val CHECKED = 1_760_000_000L

    /** Eine App mit allem, was VirusTotal liefern kann. */
    val fullApp = threeVetoes.with {
        it.copy(
            meaningfulName = "com.example.turbocleanermax.apk",
            names = listOf("com.example.turbocleanermax.apk", "turbo-cleaner-max-2026-free-download-latest-version.apk", "base.apk"),
            typeExtension = "apk", typeTags = listOf("android", "apk"), tags = listOf("apk", "obfuscated"),
            magic = "Zip archive data, at least v2.0 to extract",
            trid = listOf(TridResult("Android Package", 71.4), TridResult("Java Archive", 19.6)),
            sha256 = "3fa94c07e1528bd60f7734c9a21e65b8d04b9a1376ec58f20d81c3496ab5e712", sha1 = "e".repeat(40), md5 = "f".repeat(32),
            popularThreatClassification = PopularThreatClassification(
                "riskware.demo", listOf(ThreatCount(3, "riskware")), listOf(ThreatCount(2, "demo"), ThreatCount(1, "cleaner"))
            ),
            reputation = -12, totalVotes = Votes(1, 4), timesSubmitted = 7, uniqueSources = 5,
            firstSubmissionDate = CHECKED - 40 * DAY, lastSubmissionDate = CHECKED - 2 * DAY, lastAnalysisDate = CHECKED,
            sandboxVerdicts = mapOf("demo" to SandboxVerdict("malicious", "Demo Sandbox", malwareNames = listOf("Demo"))),
            crowdsourcedYaraResults = listOf(YaraResult("demo_rule", "demo_rules", "Matches a made-up pattern", "Demo")),
            androguard = AndroguardInfo(
                packageName = "com.example.turbocleanermax", mainActivity = "com.example.turbocleanermax.MainActivity",
                minSdkVersion = JsonPrimitive("24"), targetSdkVersion = JsonPrimitive("34"),
                activities = listOf("com.example.turbocleanermax.MainActivity"),
                permissions = buildJsonObject { put("android.permission.READ_SMS", "x"); put("android.permission.INTERNET", "x") }
            )
        )
    }

    /** Wie der Bericht eines Links: 93 Engines, die meisten sagen ausdrücklich „harmless“. */
    val link = FileReportResponse(
        ReportData(
            "a".repeat(64), "url",
            ReportAttributes(
                lastAnalysisStats = AnalysisStats(harmless = 58, malicious = 1, undetected = 34, timeout = 2),
                lastAnalysisResults = List(95) { i ->
                    val c = when { i == 26 -> "malicious"; i == 40 || i == 71 -> "timeout"; i % 5 < 2 && i < 88 -> "undetected"; else -> "harmless" }
                    val name = "Demo Engine ${i.toString().padStart(2, '0')}"
                    name to EngineResult(name, c, if (c == "malicious") "phishing" else null)
                }.toMap(),
                url = "https://shop.example.com/deals/summer/2026/very-long-page-name-that-has-to-wrap?ref=mail",
                finalUrl = "https://shop.example.com/login", title = "Example Shop",
                lastHttpResponseCode = 200, lastHttpResponseContentLength = 48_213,
                categories = mapOf("Demo" to "shopping"), redirectionChain = listOf("https://mail.example.org/out?id=4711"),
                targetedBrand = buildJsonObject { put("Demo Engine 26", "Example Bank") },
                trackers = Json.parseToJsonElement(
                    """{"Demo Analytics": [{"id": "DA-4711", "timestamp": 1759900000, "url": "https://stats.example.net/a.js"}]}"""
                ),
                htmlMeta = Json.parseToJsonElement("""{"description": ["Summer deals, up to 70 % off."], "viewport": ["width=device-width"]}"""),
                lastHttpResponseHeaders = buildJsonObject { put("Content-Type", "text/html"); put("Server", "demo") },
                lastHttpResponseCookies = buildJsonObject { put("session", "demo") },
                lastHttpResponseContentSha256 = "3fa94c07e1528bd60f7734c9a21e65b8d04b9a1376ec58f20d81c3496ab5e712",
                lastModificationDate = CHECKED, tags = listOf("demo-tag"),
                totalVotes = Votes(2, 0), firstSubmissionDate = CHECKED - 40 * DAY, lastAnalysisDate = CHECKED
            )
        )
    )

    private fun FileReportResponse.with(change: (ReportAttributes) -> ReportAttributes) =
        copy(data = data.copy(attributes = change(data.attributes)))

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
