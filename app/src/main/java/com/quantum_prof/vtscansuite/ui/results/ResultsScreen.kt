// ui/results/ResultsScreen.kt
package com.quantum_prof.vtscansuite.ui.results

import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import com.quantum_prof.vtscansuite.data.model.AndroguardInfo
import com.quantum_prof.vtscansuite.data.model.EngineResult
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.ReportAttributes
import com.quantum_prof.vtscansuite.ui.components.CopyableField
import com.quantum_prof.vtscansuite.ui.components.ExpandableCard
import com.quantum_prof.vtscansuite.ui.components.GradientButton
import com.quantum_prof.vtscansuite.data.model.CommentData
import com.quantum_prof.vtscansuite.ui.components.LocalShowHelp
import com.quantum_prof.vtscansuite.ui.components.KeyValueRow
import com.quantum_prof.vtscansuite.ui.components.Pill
import com.quantum_prof.vtscansuite.ui.components.SectionCard
import com.quantum_prof.vtscansuite.ui.components.SectionHeader
import com.quantum_prof.vtscansuite.ui.components.StatBar
import com.quantum_prof.vtscansuite.ui.components.TagFlow
import com.quantum_prof.vtscansuite.ui.components.votering.RingTimeline
import com.quantum_prof.vtscansuite.ui.components.votering.Ballot
import com.quantum_prof.vtscansuite.ui.components.votering.RingAnswer
import com.quantum_prof.vtscansuite.ui.components.votering.VoteRing
import com.quantum_prof.vtscansuite.ui.components.votering.VoteRingDefaults
import com.quantum_prof.vtscansuite.ui.components.votering.VoteTally
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
import com.quantum_prof.vtscansuite.ui.components.votering.toTally
import com.quantum_prof.vtscansuite.ui.theme.ExpressiveColors
import com.quantum_prof.vtscansuite.ui.theme.expressive
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.asDisplayString
import com.quantum_prof.vtscansuite.ui.util.formatEpochSeconds
import com.quantum_prof.vtscansuite.ui.util.formatFileSize
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
import com.quantum_prof.vtscansuite.ui.components.BarTitle
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.scan.Refresh
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.ui.components.AppActions
import com.quantum_prof.vtscansuite.ui.components.votering.RingScrub
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.rememberRingScrub
import com.quantum_prof.vtscansuite.ui.components.votering.scrubbable
import com.quantum_prof.vtscansuite.ui.wording.VerdictText
import com.quantum_prof.vtscansuite.ui.wording.Words
import com.quantum_prof.vtscansuite.ui.wording.words
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Laienverständliche Erklärungen je Abschnitt – erklären auch die einzelnen Unterpunkte. */
private object Help {
    const val DETECTION = "How VirusTotal's security engines judged this item.\n" +
        "• Malicious — the engine believes it is harmful.\n" +
        "• Suspicious — the engine is unsure but sees warning signs.\n" +
        "• Harmless — the engine explicitly rates it as harmless.\n" +
        "• Undetected — the engine scanned it and found nothing.\n" +
        "• Unsupported / Timeout / Failure — the engine could not analyse it."
    const val THREAT = "VirusTotal's aggregated guess at what this threat is, based on the labels many engines assigned.\n" +
        "• Suggested label — the single most likely name.\n" +
        "• Categories — the type of threat (trojan, adware, …).\n" +
        "• Family names — specific malware families and how many engines named each."
    const val FILE_IDENTITY = "What this file actually is.\n" +
        "• Name / Other names — filenames it has been seen under.\n" +
        "• Type & Extension — the detected file format.\n" +
        "• Size — the file size.\n" +
        "• Magic — a signature describing the format from its first bytes.\n" +
        "• TrID — a probability guess of the file type from its content."
    const val URL = "Details about the scanned link.\n" +
        "• URL / Final URL — the address you scanned and where it ends up after redirects.\n" +
        "• Page title & HTTP status — what the server returned.\n" +
        "• Categories — topic labels vendors assign to the site.\n" +
        "• Threat names — threats associated with the URL, if any."
    const val DOMAIN = "What VirusTotal knows about the website the link belongs to, independent of this one page.\n" +
        "• Verdict — how security engines judge the whole domain.\n" +
        "• Registered — when the domain was registered. Very new domains are a common sign of phishing.\n" +
        "• Popularity — its rank in public top-site lists, if it is listed at all.\n" +
        "• Categories — topic labels vendors assign to the site."
    const val COMMENTS = "Notes other VirusTotal users left about this item, newest first. They often explain what a file really does or warn about a scam.\n" +
        "• Anyone with an account can write one, and nobody checks them. Treat them as hints, not facts.\n" +
        "• ▲ / ▼ — how other users rated the comment.\n" +
        "• Loading them is a separate request and counts against your daily quota."
    const val HASHES = "Cryptographic fingerprints of the file — unique IDs you can use to look it up elsewhere or to prove two files are identical. Tap any value to copy it.\n" +
        "• SHA-256 / SHA-1 / MD5 — standard content hashes (SHA-256 is the strongest).\n" +
        "• SSDEEP / TLSH — \"fuzzy\" hashes that also match near-identical files.\n" +
        "• VHASH / Authentihash / Permhash — VirusTotal and signature/permission-based fingerprints."
    const val HISTORY = "How long VirusTotal has known this item and what the community thinks.\n" +
        "• First seen / Last submitted / Last analysis — key dates.\n" +
        "• Times submitted / Unique sources — how often and by how many different submitters.\n" +
        "• Reputation — a score (negative = bad, positive = trusted).\n" +
        "• Community votes — harmless vs. malicious votes from VirusTotal users."
    const val ANDROID = "Static analysis of the Android app via Androguard (without running it).\n" +
        "• Package / Main activity — the app's ID and entry screen.\n" +
        "• Version code — the app's internal build number.\n" +
        "• Min / Target SDK — the Android versions it supports and targets."
    const val PERMISSIONS = "Android permissions the app requests. Highlighted entries are sensitive — they can access SMS, calls, contacts, location, camera, microphone or storage. Many dangerous permissions on an unknown app is a red flag."
    const val SANDBOX = "Verdicts from automated sandboxes that actually ran the file in an isolated environment to watch its behaviour.\n" +
        "• Sandbox name — which analysis system produced the verdict.\n" +
        "• Category — its overall judgement (e.g. malicious).\n" +
        "• Malware names / classification — threats the sandbox observed at runtime."
    const val YARA = "Community-contributed YARA rules that matched this file. Each rule is a pattern describing known malware or noteworthy traits.\n" +
        "• Rule name & description — what the rule looks for.\n" +
        "• Ruleset & author — where the rule comes from."
    const val SIGNATURE = "Digital code-signing details: who signed the file and whether the signature is valid. A trusted, valid signature makes tampering less likely."
    const val PE = "Internal structure of a Windows executable (PE format): its sections, imported libraries and header fields. Unusual imports or packed sections can hint at malicious behaviour."
    const val EXIF = "Metadata embedded in the file by the tool that created it — for example author, software, camera model and timestamps."
    const val ENGINES = "The individual verdict from each security vendor.\n" +
        "• Flagged — engines that rated this item as malicious or suspicious (with the threat name they used).\n" +
        "• The rest reported no threat, or could not scan this file type."
    const val ADDITIONAL = "Every other field VirusTotal returned for this item that doesn't have a dedicated section above — shown exactly as the API delivered it, so nothing is hidden (e.g. packers, Sigma/IDS results, format-specific metadata, capabilities…)."
}

/**
 * Top-Level-`attributes`-Schlüssel, die bereits eine eigene Karte oben haben. Alles andere
 * aus der Roh-JSON landet im Detailed-Modus in „Additional data" – so fehlt garantiert nichts.
 */
private val HANDLED_ATTR_KEYS = setOf(
    "last_analysis_stats", "last_analysis_results",
    "meaningful_name", "names", "size", "magic",
    "type_description", "type_extension", "type_tags", "tags", "trid",
    "md5", "sha1", "sha256", "ssdeep", "tlsh", "vhash", "authentihash", "permhash",
    "reputation", "total_votes",
    "first_submission_date", "last_submission_date", "last_analysis_date", "creation_date",
    "times_submitted", "unique_sources",
    "popular_threat_classification",
    "sandbox_verdicts", "crowdsourced_yara_results",
    "androguard", "signature_info", "pe_info", "exiftool",
    "url", "final_url", "title", "categories",
    "last_http_response_code", "last_http_response_content_length",
    "redirection_chain", "outgoing_links", "threat_names"
)

internal data class VerdictStyle(
    val color: Color,
    val container: Color,
    val onContainer: Color
)

@Composable
internal fun verdictStyleFor(tally: VoteTally, e: ExpressiveColors): VerdictStyle = when {
    tally.vetoes > 1 -> VerdictStyle(e.danger, e.dangerContainer, e.onDangerContainer)
    // Ein einzelnes Veto kann ein Fehlalarm sein: rot ist dann nur das Segment, nicht die Karte.
    tally.vetoes == 1 || tally.total == 0 -> VerdictStyle(
        color = MaterialTheme.colorScheme.primary,
        container = MaterialTheme.colorScheme.surfaceContainerHighest,
        onContainer = MaterialTheme.colorScheme.onSurface
    )
    tally.doubts > 0 -> VerdictStyle(e.warning, e.warningContainer, e.onWarningContainer)
    else -> VerdictStyle(e.safe, e.safeContainer, e.onSafeContainer)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    report: FileReportResponse,
    /** Nur bei Link-Berichten: Prüfung der Domain, zu der der Link gehört. */
    domainInfo: DomainInfo? = null,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onBackClick: () -> Unit,
    showHelp: Boolean = true,
    /** Stimmen und Kommentar-Karte zeigen (Einstellung). */
    showCommunity: Boolean = true,
    comments: CommentsInfo = CommentsInfo.NotLoaded,
    onLoadComments: () -> Unit = {},
    reveal: VerdictReveal = VerdictReveal.Done,
    /** Ob gerade nach einer neueren Fassung des gespeicherten Berichts gefragt wird. */
    refresh: Refresh = Refresh.DONE,
    /** Verbindet den Ring mit dem Scan-Fenster oder einer Liste. */
    ringModifier: Modifier = Modifier,
    /** Einmaliger Hinweis, dass sich der Ring abtasten lässt. */
    showRingHint: Boolean = false,
    onRingHintShown: () -> Unit = {},
    /** Die App auf diesem Telefon, zu der der Bericht gehört. */
    installedApp: InstalledApp? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val attr = report.data.attributes
    val stats = attr.lastAnalysisStats
    val e = MaterialTheme.expressive

    // Systemzurück → zurück zum Dashboard (statt die App zu schließen)
    BackHandler { onBackClick() }

    val tally = remember(stats) { stats.toTally() }
    val style = verdictStyleFor(tally, e)
    val words = words()
    val text = remember(tally, words) { words.verdict(tally) }
    val isUrl = attr.url != null
    val hasHashes = attr.sha256 != null || attr.sha1 != null || attr.md5 != null ||
            attr.ssdeep != null || attr.tlsh != null || attr.vhash != null

    // Anzeigemodus: Quick (Wesentliches) vs. Detailed (ALLE API-Infos). Quick ist der Default.
    var detailed by rememberSaveable { mutableStateOf(false) }

    // Engine-Filter
    var onlyDetections by remember { mutableStateOf(tally.vetoes + tally.doubts > 0) }
    val sortedEngines = remember(attr.lastAnalysisResults) {
        attr.lastAnalysisResults.values.sortedWith(
            compareByDescending<EngineResult> { it.category == "malicious" }
                .thenByDescending { it.category == "suspicious" }
                .thenBy { it.engineName.lowercase() }
        )
    }
    val visibleEngines = remember(sortedEngines, onlyDetections) {
        if (onlyDetections) sortedEngines.filter { it.category == "malicious" || it.category == "suspicious" }
        else sortedEngines
    }
    val detectionEngines = remember(sortedEngines) {
        sortedEngines.filter { it.category == "malicious" || it.category == "suspicious" }
    }
    val detectionCount = detectionEngines.size
    // In Quick nur Detektionen, in Detailed die (gefilterte) volle Liste.
    val enginesToShow = if (detailed) visibleEngines else detectionEngines
    val enginesNow = rememberUpdatedState(enginesToShow)
    val res = LocalResources.current

    val ballots = remember(attr) { ballotsOf(attr.lastAnalysisResults.values, stats) }

    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Die Zeile, zu der gerade aus dem Ring gesprungen wurde.
    var litEngine by remember { mutableStateOf<String?>(null) }
    val byName = remember(attr.lastAnalysisResults) { attr.lastAnalysisResults.values.associateBy { it.engineName } }
    // Ohne Namen (nur Summen) gibt es nichts abzutasten.
    val canScrub = ballots.first().engine.isNotEmpty()
    val scrub = rememberRingScrub(
        count = ballots.size,
        key = ballots to words,
        spoken = { seat ->
            val engine = ballots[seat].engine
            res.getString(R.string.ring_a11y_seat, engine, byName[engine]?.let(words::engine).orEmpty())
        },
        isRaised = { ballots[it].vote.isRaised },
        onTick = { triggerHaptic(view, if (ballots[it].vote == Vote.VETO) HapticType.CLICK else HapticType.TICK) },
        onOpen = { seat ->
            val engine = ballots[seat].engine
            val row = enginesNow.value.indexOfFirst { it.engineName == engine }
            if (row >= 0) scope.launch {
                triggerHaptic(view, HapticType.CLICK)
                // Hinter den Engines kommen nur noch der Knopf und der Abstand.
                val first = list.layoutInfo.totalItemsCount - AFTER_ENGINES - enginesNow.value.size
                list.animateScrollToItem(first + row, -list.layoutInfo.viewportSize.height / 3)
                litEngine = null
                litEngine = engine
            }
        },
        openLabel = stringResource(R.string.ring_a11y_show),
        verdict = text.title
    ).takeIf { canScrub }
    val hint = rememberSaveable { showRingHint }
    if (hint && canScrub) LaunchedEffect(Unit) { onRingHintShown() }

    // Alle Roh-Felder, die keine eigene Karte haben → „Additional data" (Detailed).
    val extraAttributes = remember(report.data.attributesRaw) {
        JsonObject(report.data.attributesRaw.filterKeys { it !in HANDLED_ATTR_KEYS })
    }

    androidx.compose.material3.Scaffold(
        modifier = Modifier
            // Einmal ansagen genügt: Die Schritte dazwischen sind nur zu sehen.
            .semantics { if (reveal.isNew) paneTitle = "${text.title}. ${text.headline}" }
            // Jede Berührung überspringt die Verkündung, ohne dem Ziel darunter etwas wegzunehmen.
            .pointerInput(reveal) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    reveal.skip()
                }
            },
        topBar = {
            TopAppBar(
                title = { BarTitle("Analysis report") },
                navigationIcon = {
                    IconButton(onClick = {
                        triggerHaptic(view, HapticType.CLICK)
                        onBackClick()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        triggerHaptic(view, if (isSaved) HapticType.CLICK else HapticType.SUCCESS)
                        onToggleSave()
                    }) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (isSaved) "Remove from saved" else "Save scan",
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        triggerHaptic(view, HapticType.CLICK)
                        shareReport(context, shareText(report, words))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        CompositionLocalProvider(LocalShowHelp provides showHelp) {
        LazyColumn(
            state = list,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
                item { ReportModeToggle(detailed = detailed, onChange = { detailed = it }) }

                item {
                    VerdictHero(
                        style, text, ballots, tally, attr.popularThreatClassification?.suggestedThreatLabel, reveal,
                        ringModifier = ringModifier,
                        scrub = scrub,
                        engineAt = { seat -> byName[ballots[seat].engine] },
                        note = when (refresh) {
                            Refresh.RUNNING -> words.refreshing
                            Refresh.FAILED -> stringResource(R.string.refresh_failed)
                            Refresh.DONE -> words.ringHint.takeIf { hint && scrub != null }
                        },
                        // Der Platz bleibt, damit unter dem Finger nichts verrutscht.
                        isNoteVisible = refresh != Refresh.DONE || scrub?.used != true
                    )
                }

                if (installedApp != null && tally.vetoes + tally.doubts > 0) {
                    detailItem(reveal) { InstalledAppCard(installedApp, tally) }
                }

                detailItem(reveal) { DetectionBreakdownCard(stats, e) }

                attr.popularThreatClassification?.let { threat ->
                    detailItem(reveal) { ThreatClassificationCard(threat) }
                }

                if (isUrl) {
                    detailItem(reveal) { UrlInfoCard(attr, detailed) }
                    domainInfo?.let { info -> detailItem(reveal) { DomainCard(info, e) } }
                } else {
                    detailItem(reveal) { FileIdentityCard(attr) }
                }

                // History & Community gehören auch in die Quick-Zusammenfassung.
                detailItem(reveal) { HistoryReputationCard(attr, e, showCommunity) }
                if (showCommunity) detailItem(reveal) { CommentsCard(comments, onLoadComments) }

                // ----- Tiefe Details nur im Detailed-Modus -----
                if (detailed) {
                    if (hasHashes) {
                        detailItem(reveal) { HashesCard(attr, report.data.id) }
                    }

                    attr.androguard?.let { ag ->
                        detailItem(reveal) { AndroidCard(ag) }
                    }

                    if (attr.sandboxVerdicts.isNotEmpty()) {
                        detailItem(reveal) { SandboxCard(attr) }
                    }

                    if (attr.crowdsourcedYaraResults.isNotEmpty()) {
                        detailItem(reveal) { YaraCard(attr) }
                    }

                    attr.signatureInfo?.let { sig ->
                        detailItem(reveal) {
                            SectionCard(title = "Signature info", icon = Icons.Default.Verified, accent = MaterialTheme.colorScheme.tertiary, help = Help.SIGNATURE) {
                                JsonDetailList(sig)
                            }
                        }
                    }

                    attr.peInfo?.let { pe ->
                        detailItem(reveal) {
                            ExpandableCard(title = "PE file structure", icon = Icons.Default.Code, accent = MaterialTheme.colorScheme.secondary, help = Help.PE) {
                                JsonDetailList(pe)
                            }
                        }
                    }

                    attr.exiftool?.let { ex ->
                        detailItem(reveal) {
                            ExpandableCard(title = "ExifTool metadata", icon = Icons.Default.Description, accent = MaterialTheme.colorScheme.secondary, help = Help.EXIF) {
                                JsonDetailList(ex)
                            }
                        }
                    }

                    // Alles Übrige, was die API liefert (auch dem Modell unbekannte Felder).
                    if (extraAttributes.isNotEmpty()) {
                        detailItem(reveal) {
                            ExpandableCard(
                                title = "Additional data",
                                icon = Icons.Default.DataObject,
                                accent = MaterialTheme.colorScheme.secondary,
                                badge = "${extraAttributes.size}",
                                help = Help.ADDITIONAL
                            ) {
                                JsonDetailList(extraAttributes)
                            }
                        }
                    }
                }

                // ----- Engine-Ergebnisse (in Quick nur, wenn es Detektionen gibt) -----
                if (detailed || detectionEngines.isNotEmpty()) {
                    detailItem(reveal) {
                        EnginesHeader(
                            total = sortedEngines.size,
                            tally = tally,
                            flagged = detectionCount,
                            onlyDetections = onlyDetections,
                            onToggle = { onlyDetections = it },
                            showFilter = detailed
                        )
                    }

                    items(enginesToShow, key = { it.engineName }, contentType = { "engine" }) { engine ->
                        Box(Modifier.appearsWith(reveal)) {
                            EngineRow(engine, e, isLit = litEngine == engine.engineName) { litEngine = null }
                        }
                    }
                }

                detailItem(reveal) {
                    GradientButton(
                        text = "View full report on VirusTotal",
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        onClick = { openVtReport(context, report) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }

                detailItem(reveal) { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

/** Der Bericht gilt einer App, die hier installiert ist: Von hier aus geht es zu Android. */
@Composable
private fun InstalledAppCard(app: InstalledApp, tally: VoteTally) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(Modifier.padding(20.dp), Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.app_on_phone, app.name), style = MaterialTheme.typography.titleMedium)
            AppActions(app, tally.vetoes, tally.doubts)
        }
    }
}

// ============================================================================
//  ANZEIGEMODUS – Quick vs. Detailed
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportModeToggle(detailed: Boolean, onChange: (Boolean) -> Unit) {
    val view = LocalView.current
    val colors = SegmentedButtonDefaults.colors(
        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer
    )
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = !detailed,
            onClick = {
                triggerHaptic(view, HapticType.CLICK)
                onChange(false)
            },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            colors = colors
        ) { Text("Quick") }
        SegmentedButton(
            selected = detailed,
            onClick = {
                triggerHaptic(view, HapticType.CLICK)
                onChange(true)
            },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            colors = colors
        ) { Text("Detailed") }
    }
}

// ============================================================================
//  HERO – Animierter Verdikt-Block
// ============================================================================
@Composable
internal fun VerdictHero(
    style: VerdictStyle,
    text: VerdictText,
    ballots: List<Ballot>,
    tally: VoteTally,
    threatLabel: String?,
    reveal: VerdictReveal,
    @Suppress("ModifierParameter") // gilt dem Ring, nicht der Karte
    ringModifier: Modifier = Modifier,
    scrub: RingScrub? = null,
    engineAt: (Int) -> EngineResult? = { null },
    /** Eine leise Zeile ganz unten in der Karte. */
    note: String? = null,
    isNoteVisible: Boolean = true
) {
    val neutral = MaterialTheme.colorScheme.surfaceContainerHighest
    val onNeutral = MaterialTheme.colorScheme.onSurface
    val clear = tally.vetoes == 0 && tally.doubts == 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .drawBehind { drawRect(lerp(neutral, style.container, reveal.verdict())) }
            .padding(vertical = 32.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        VoteRing(
            ballots = ballots,
            modifier = ringModifier.then(if (scrub != null) Modifier.scrubbable(scrub) else Modifier),
            scrub = scrub,
            growsFromMini = true,
            time = reveal.time,
            castColor = onNeutral.copy(alpha = 0.45f),
            colors = VoteRingDefaults.colors(
                // Nur ohne Einwände trägt der ganze Ring die Farbe des Urteils. Sonst treten die
                // übrigen Stimmen zurück, damit Vetos und Verdachtsfälle sofort auffallen.
                clear = if (clear) style.color else style.onContainer.copy(alpha = 0.3f),
                abstained = style.onContainer.copy(alpha = 0.6f),
                open = onNeutral.copy(alpha = 0.45f)
            )
        ) {
            val engine = scrub?.seat?.takeIf { it >= 0 }?.let(engineAt)
            if (engine != null) SeatAnswer(engine, style.onContainer)
            else RingAnswer(
                text.answer,
                style.onContainer,
                Modifier.graphicsLayer {
                    val shown = reveal.verdict()
                    alpha = shown
                    scaleX = 0.8f + 0.2f * shown
                    scaleY = scaleX
                }
            )
        }
        Column(
            modifier = Modifier
                .padding(top = 20.dp)
                .appearsWith(reveal),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = text.headline,
                style = MaterialTheme.typography.titleLarge,
                color = style.onContainer,
                textAlign = TextAlign.Center
            )
            text.detail?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.onContainer.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center
                )
            }
            if (threatLabel != null) {
                Box(Modifier.padding(top = 6.dp)) {
                    Pill(
                        text = threatLabel,
                        container = style.onContainer.copy(alpha = 0.14f),
                        content = style.onContainer,
                        icon = Icons.Default.BugReport
                    )
                }
            }
            if (note != null) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.onContainer.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .then(if (isNoteVisible) Modifier else Modifier.alpha(0f).clearAndSetSemantics {})
                )
            }
        }
    }
}

/** Wer unter dem Finger liegt und was die Engine gesagt hat. */
@Composable
private fun SeatAnswer(engine: EngineResult, color: Color) {
    val density = LocalDensity.current
    // In der Mitte ist nur so viel Platz: Große Schrift wächst mit, aber nicht über den Ring.
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.3f))) {
        Column(
            modifier = Modifier.width(132.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                // „SUPERAntiSpyware“ bricht vor „Spyware“ um, nicht mitten darin.
                engine.engineName.replace(Regex("(?<=[a-z])(?=[A-Z])"), "\u200B"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = color,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                // „Trojan.Generic.123“ hat keine Leerzeichen: an den Punkten umbrechen, nicht mitten im Wort.
                words().engine(engine).replace(Regex("[./:]"), "$0\u200B"),
                style = MaterialTheme.typography.bodySmall,
                color = when (Vote.of(engine.category)) {
                    Vote.VETO -> MaterialTheme.expressive.danger
                    Vote.DOUBT -> MaterialTheme.expressive.warning
                    else -> color.copy(alpha = 0.82f)
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Einträge der Liste hinter den Engines: der Knopf zu VirusTotal und der Abstand. */
private const val AFTER_ENGINES = 2

/** Erscheint mit dem Urteil: Die Zahlen darunter dürfen es nicht vorwegnehmen. */
private fun Modifier.appearsWith(reveal: VerdictReveal): Modifier = graphicsLayer {
    val shown = reveal.verdict()
    // In der Stille unsichtbar vorzeichnen: Sonst geschieht das erste Zeichnen genau beim
    // Urteil und verschluckt dessen Bilder.
    alpha = if (reveal.time() < RingTimeline.QUIET) 0.004f else shown
    translationY = (1f - shown) * 16.dp.toPx()
}

private fun LazyListScope.detailItem(reveal: VerdictReveal, content: @Composable () -> Unit) =
    item { Box(Modifier.appearsWith(reveal)) { content() } }

// ============================================================================
//  ERKENNUNGS-AUFSCHLÜSSELUNG
// ============================================================================
@Composable
private fun DetectionBreakdownCard(
    stats: com.quantum_prof.vtscansuite.data.model.AnalysisStats,
    e: ExpressiveColors
) {
    val words = words()
    SectionCard(
        title = words.overviewTitle,
        subtitle = words.overviewText(stats.total),
        icon = Icons.Default.Insights,
        accent = MaterialTheme.colorScheme.primary,
        help = Help.DETECTION
    ) {
        val total = stats.total
        StatBar("Malicious", stats.malicious, total, e.danger)
        StatBar("Suspicious", stats.suspicious, total, e.warning)
        StatBar("Harmless", stats.harmless, total, e.safe)
        StatBar("Undetected", stats.undetected, total, MaterialTheme.colorScheme.outline)
        if (stats.typeUnsupported > 0 || stats.timeout > 0 || stats.failure > 0 || stats.confirmedTimeout > 0) {
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (stats.typeUnsupported > 0) MiniStat("Unsupported", stats.typeUnsupported)
                if (stats.timeout + stats.confirmedTimeout > 0) MiniStat("Timeout", stats.timeout + stats.confirmedTimeout)
                if (stats.failure > 0) MiniStat("Failure", stats.failure)
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: Int) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("$value", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ============================================================================
//  BEDROHUNGS-KLASSIFIZIERUNG
// ============================================================================
@Composable
private fun ThreatClassificationCard(
    threat: com.quantum_prof.vtscansuite.data.model.PopularThreatClassification
) {
    SectionCard(
        title = "Threat classification",
        icon = Icons.Default.BugReport,
        accent = MaterialTheme.expressive.danger,
        help = Help.THREAT
    ) {
        threat.suggestedThreatLabel?.let { label ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.expressive.dangerContainer
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Gavel, contentDescription = null, tint = MaterialTheme.expressive.onDangerContainer)
                    Column {
                        Text("Suggested label", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.expressive.onDangerContainer.copy(alpha = 0.8f))
                        Text(
                            label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.expressive.onDangerContainer
                        )
                    }
                }
            }
        }
        if (threat.popularThreatCategory.isNotEmpty()) {
            Text("Categories", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TagFlow(
                tags = threat.popularThreatCategory.map { "${it.value} (${it.count})" },
                container = MaterialTheme.expressive.dangerContainer,
                content = MaterialTheme.expressive.onDangerContainer
            )
        }
        if (threat.popularThreatName.isNotEmpty()) {
            Text("Family names", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TagFlow(
                tags = threat.popularThreatName.map { "${it.value} (${it.count})" },
                container = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

// ============================================================================
//  DATEI-IDENTITÄT
// ============================================================================
@Composable
private fun FileIdentityCard(attr: ReportAttributes) {
    SectionCard(
        title = "File identity",
        icon = Icons.Default.Description,
        accent = MaterialTheme.colorScheme.secondary,
        help = Help.FILE_IDENTITY
    ) {
        attr.meaningfulName?.let { KeyValueRow("Name", it) }
        attr.typeDescription?.let { KeyValueRow("Type", it) }
        attr.typeExtension?.let { KeyValueRow("Extension", ".$it") }
        KeyValueRow("Size", formatFileSize(attr.size))
        attr.magic?.let { KeyValueRow("Magic", it) }

        if (attr.typeTags.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            TagFlow(attr.typeTags)
        }
        if (attr.tags.isNotEmpty()) {
            Text("Tags", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TagFlow(
                attr.tags,
                container = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
        if (attr.trid.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text("TrID analysis", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            attr.trid.take(5).forEach { trid ->
                StatBar(trid.fileType, trid.probability.toInt(), 100, MaterialTheme.colorScheme.secondary)
            }
        }
        if (attr.names.size > 1) {
            Spacer(Modifier.height(2.dp))
            Text("Other known names (${attr.names.size})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            attr.names.take(8).forEach { name ->
                Text("• $name", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ============================================================================
//  URL-INFO (für /urls Berichte)
// ============================================================================
@Composable
private fun UrlInfoCard(attr: ReportAttributes, detailed: Boolean) {
    SectionCard(
        title = "URL details",
        icon = Icons.Default.Link,
        accent = MaterialTheme.colorScheme.primary,
        help = Help.URL
    ) {
        attr.url?.let { CopyableField("URL", it) }
        attr.finalUrl?.takeIf { it != attr.url }?.let { CopyableField("Final URL", it) }
        attr.title?.let { KeyValueRow("Page title", it) }
        attr.lastHttpResponseCode?.let { KeyValueRow("HTTP status", "$it") }
        attr.lastHttpResponseContentLength?.let { KeyValueRow("Content length", formatFileSize(it)) }

        val categories = remember(attr.categories) { attr.categories.values.distinct() }
        if (categories.isNotEmpty()) {
            Text("Categories", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TagFlow(
                tags = categories,
                container = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        if (attr.threatNames.isNotEmpty()) {
            Text("Threat names", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TagFlow(
                tags = attr.threatNames,
                container = MaterialTheme.expressive.dangerContainer,
                content = MaterialTheme.expressive.onDangerContainer
            )
        }
    }

    if (detailed && attr.redirectionChain.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        ExpandableCard(
            title = "Redirection chain",
            icon = Icons.AutoMirrored.Filled.AltRoute,
            accent = MaterialTheme.colorScheme.secondary,
            badge = "${attr.redirectionChain.size}"
        ) {
            attr.redirectionChain.forEach { link ->
                Text("• $link", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    if (detailed && attr.outgoingLinks.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        ExpandableCard(
            title = "Outgoing links",
            icon = Icons.Default.Language,
            accent = MaterialTheme.colorScheme.secondary,
            badge = "${attr.outgoingLinks.size}"
        ) {
            attr.outgoingLinks.take(40).forEach { link ->
                Text("• $link", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ============================================================================
//  DOMAIN (nur Link-Berichte)
// ============================================================================
@Composable
private fun DomainCard(info: DomainInfo, e: ExpressiveColors) {
    SectionCard(
        title = "Domain",
        subtitle = info.domain,
        icon = Icons.Default.Public,
        accent = MaterialTheme.colorScheme.secondary,
        help = Help.DOMAIN
    ) {
        when (info) {
            is DomainInfo.Loading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                Text(
                    "Checking the domain…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            is DomainInfo.Unavailable -> Text(
                if (info.notFound) "VirusTotal has no record of this domain yet."
                else "The domain report couldn't be loaded. It is tried again the next time you open this report.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            is DomainInfo.Ready -> {
                val a = info.attributes
                val s = a.lastAnalysisStats
                val words = words()
                val flagged = s.malicious + s.suspicious
                KeyValueRow(
                    "Verdict",
                    when {
                        s.total == 0 -> "Not analyzed"
                        flagged == 0 -> "${words.short(s.toTally())} (${s.total} engines)"
                        else -> "$flagged of ${s.total} engines flag it"
                    },
                    when {
                        s.malicious > 0 -> e.danger
                        s.suspicious > 0 -> e.warning
                        s.total > 0 -> e.safe
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                a.creationDate?.let { created ->
                    val ageDays = domainAgeDays(created, System.currentTimeMillis() / 1000)
                    val isNew = ageDays != null && ageDays < NEW_DOMAIN_DAYS
                    KeyValueRow(
                        "Registered",
                        formatEpochSeconds(created) + if (isNew) " · only $ageDays days ago" else "",
                        if (isNew) e.warning else MaterialTheme.colorScheme.onSurface
                    )
                }
                a.registrar?.let { KeyValueRow("Registrar", it) }
                a.reputation?.let {
                    val repColor = if (it < 0) e.danger else if (it > 0) e.safe else MaterialTheme.colorScheme.onSurface
                    KeyValueRow("Reputation", "$it", repColor)
                }
                val best = remember(a.popularityRanks) {
                    a.popularityRanks.mapNotNull { (list, r) -> r.rank?.let { list to it } }.minByOrNull { it.second }
                }
                KeyValueRow(
                    "Popularity",
                    best?.let { (list, rank) -> "Top ${"%,d".format(rank)} ($list)" } ?: "Not in any top-site list"
                )
                a.totalVotes?.takeIf { it.harmless + it.malicious > 0 }?.let { v ->
                    KeyValueRow("Community votes", "${v.harmless} harmless · ${v.malicious} malicious")
                }
                val categories = remember(a.categories) { a.categories.values.distinct() }
                if (categories.isNotEmpty()) {
                    Text("Categories", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TagFlow(
                        tags = categories,
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

/** Ab wann eine Domain als "neu" gilt. Phishing-Seiten sind meist nur Tage oder Wochen alt. */
internal const val NEW_DOMAIN_DAYS = 30

/** Alter in Tagen; null bei Daten in der Zukunft (fehlerhafte WHOIS-Angaben). */
internal fun domainAgeDays(createdEpochSec: Long, nowEpochSec: Long): Long? =
    (nowEpochSec - createdEpochSec).takeIf { it >= 0 }?.div(86_400)

// ============================================================================
//  HASHES
// ============================================================================
@Composable
private fun HashesCard(attr: ReportAttributes, fallbackSha256: String) {
    SectionCard(
        title = "Hashes & signatures",
        subtitle = "Tap any value to copy",
        icon = Icons.Default.Fingerprint,
        accent = MaterialTheme.colorScheme.primary,
        help = Help.HASHES
    ) {
        CopyableField("SHA-256", attr.sha256 ?: fallbackSha256)
        attr.sha1?.let { CopyableField("SHA-1", it) }
        attr.md5?.let { CopyableField("MD5", it) }
        attr.ssdeep?.let { CopyableField("SSDEEP", it) }
        attr.tlsh?.let { CopyableField("TLSH", it) }
        attr.vhash?.let { CopyableField("VHASH", it) }
        attr.authentihash?.let { CopyableField("Authentihash", it) }
        attr.permhash?.let { CopyableField("Permhash", it) }
    }
}

// ============================================================================
//  HISTORIE & REPUTATION
// ============================================================================
@Composable
private fun HistoryReputationCard(attr: ReportAttributes, e: ExpressiveColors, showCommunity: Boolean) {
    SectionCard(
        title = if (showCommunity) "History & community" else "History",
        icon = Icons.Default.CalendarMonth,
        accent = MaterialTheme.colorScheme.tertiary,
        help = Help.HISTORY
    ) {
        attr.firstSubmissionDate?.let { KeyValueRow("First seen", formatEpochSeconds(it)) }
        attr.lastSubmissionDate?.let { KeyValueRow("Last submitted", formatEpochSeconds(it)) }
        attr.lastAnalysisDate?.let { KeyValueRow("Last analysis", formatEpochSeconds(it)) }
        attr.creationDate?.let { KeyValueRow("Creation date", formatEpochSeconds(it)) }
        attr.timesSubmitted?.let { KeyValueRow("Times submitted", "$it×") }
        attr.uniqueSources?.let { KeyValueRow("Unique sources", "$it") }
        attr.reputation?.let {
            val repColor = if (it < 0) e.danger else if (it > 0) e.safe else MaterialTheme.colorScheme.onSurface
            KeyValueRow("Reputation", "$it", repColor)
        }

        attr.totalVotes?.takeIf { showCommunity }?.let { votes ->
            Spacer(Modifier.height(4.dp))
            Text("Community votes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VoteChip(Icons.Default.ThumbUp, votes.harmless, "Harmless", e.safe, e.safeContainer, e.onSafeContainer)
                VoteChip(Icons.Default.ThumbDown, votes.malicious, "Malicious", e.danger, e.dangerContainer, e.onDangerContainer)
            }
        }
    }
}

// ============================================================================
//  COMMUNITY-KOMMENTARE (auf Knopfdruck)
// ============================================================================
@Composable
private fun CommentsCard(info: CommentsInfo, onLoad: () -> Unit) {
    SectionCard(
        title = "Community comments",
        icon = Icons.AutoMirrored.Filled.Comment,
        accent = MaterialTheme.colorScheme.tertiary,
        help = Help.COMMENTS
    ) {
        when (info) {
            CommentsInfo.NotLoaded, CommentsInfo.Failed -> {
                if (info == CommentsInfo.Failed) {
                    Text(
                        "The comments couldn't be loaded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Text(
                    "Not part of the report: loading them uses one request from your daily quota.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onLoad) {
                    Text(if (info == CommentsInfo.Failed) "Try again" else "Load comments")
                }
            }

            CommentsInfo.Loading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                Text("Loading comments…", style = MaterialTheme.typography.bodyMedium)
            }

            is CommentsInfo.Ready -> {
                if (info.comments.isEmpty()) {
                    Text(
                        "Nobody has commented on this yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        "Written by VirusTotal users, not checked by anyone. Links in comments can't be opened from here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    info.comments.forEach { CommentItem(it) }
                }
            }
        }
    }
}

@Composable
private fun CommentItem(comment: CommentData) {
    val a = comment.attributes
    var expanded by remember(comment.id) { mutableStateOf(false) }
    // Nur Klartext: kein Linkify, kein HTML. Sehr lange Kommentare werden gekürzt.
    val text = remember(a.text) { a.text.trim().take(CommentsInfo.MAX_CHARS) }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                a.date?.let {
                    Text(
                        formatEpochSeconds(it),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                a.votes?.takeIf { it.positive + it.negative > 0 }?.let { v ->
                    Text(
                        "▲ ${v.positive}  ▼ ${v.negative}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (expanded) Int.MAX_VALUE else 6,
                overflow = TextOverflow.Ellipsis
            )
            if (a.tags.isNotEmpty()) TagFlow(tags = a.tags.take(8))
        }
    }
}

@Composable
private fun VoteChip(icon: ImageVector, count: Int, label: String, accent: Color, container: Color, onContainer: Color) {
    Surface(shape = MaterialTheme.shapes.medium, color = container) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text("$count", fontWeight = FontWeight.Black, color = onContainer)
            Text(label, style = MaterialTheme.typography.labelMedium, color = onContainer.copy(alpha = 0.8f))
        }
    }
}

// ============================================================================
//  ANDROID / APK
// ============================================================================
@Composable
private fun AndroidCard(ag: AndroguardInfo) {
    val permissionKeys = remember(ag) { ag.permissions?.keys?.sorted() ?: emptyList() }
    SectionCard(
        title = "Android app analysis",
        subtitle = "Androguard",
        icon = Icons.Default.Android,
        accent = MaterialTheme.colorScheme.primary,
        help = Help.ANDROID
    ) {
        ag.packageName?.let { KeyValueRow("Package", it) }
        ag.mainActivity?.let { KeyValueRow("Main activity", it) }
        ag.internalVersionCode.asDisplayString()?.let { KeyValueRow("Version code", it) }
        ag.minSdkVersion.asDisplayString()?.let { KeyValueRow("Min SDK", it) }
        ag.targetSdkVersion.asDisplayString()?.let { KeyValueRow("Target SDK", it) }
    }

    Spacer(Modifier.height(16.dp))

    if (permissionKeys.isNotEmpty()) {
        ExpandableCard(
            title = "Permissions",
            icon = Icons.Default.Key,
            accent = MaterialTheme.expressive.warning,
            badge = "${permissionKeys.size}",
            help = Help.PERMISSIONS
        ) {
            permissionKeys.forEach { perm ->
                PermissionRow(perm)
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    AppComponentSection("Activities", Icons.Default.Apps, ag.activities)
    AppComponentSection("Services", Icons.Default.Science, ag.services)
    AppComponentSection("Receivers", Icons.Default.Policy, ag.receivers)
    AppComponentSection("Providers", Icons.AutoMirrored.Filled.Article, ag.providers)
    if (ag.libraries.isNotEmpty()) AppComponentSection("Libraries", Icons.Default.Code, ag.libraries)

    ag.certificate?.let { cert ->
        ExpandableCard(title = "Certificate", icon = Icons.Default.Verified, accent = MaterialTheme.colorScheme.tertiary) {
            JsonDetailList(cert)
        }
    }
}

@Composable
private fun PermissionRow(perm: String) {
    val short = perm.substringAfterLast('.')
    val dangerous = perm.contains("SMS", true) || perm.contains("CALL", true) ||
            perm.contains("LOCATION", true) || perm.contains("CONTACTS", true) ||
            perm.contains("CAMERA", true) || perm.contains("RECORD_AUDIO", true) ||
            perm.contains("READ_PHONE", true) || perm.contains("STORAGE", true)
    val accent = if (dangerous) MaterialTheme.expressive.danger else MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(
            if (dangerous) Icons.Default.Warning else Icons.Default.Lock,
            contentDescription = null, tint = accent, modifier = Modifier.size(16.dp)
        )
        Column {
            Text(short, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(perm, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AppComponentSection(title: String, icon: ImageVector, items: List<String>) {
    if (items.isEmpty()) return
    ExpandableCard(title = title, icon = icon, accent = MaterialTheme.colorScheme.secondary, badge = "${items.size}") {
        items.forEach { item ->
            Text("• $item", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    Spacer(Modifier.height(16.dp))
}

// ============================================================================
//  SANDBOX
// ============================================================================
@Composable
private fun SandboxCard(attr: ReportAttributes) {
    SectionCard(
        title = "Sandbox verdicts",
        icon = Icons.Default.Science,
        accent = MaterialTheme.colorScheme.secondary,
        help = Help.SANDBOX
    ) {
        attr.sandboxVerdicts.forEach { (_, v) ->
            val malicious = v.category?.contains("malicious", true) == true
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = if (malicious) MaterialTheme.expressive.dangerContainer else MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (malicious) Icons.Default.GppBad else Icons.Default.GppGood,
                            contentDescription = null,
                            tint = if (malicious) MaterialTheme.expressive.danger else MaterialTheme.expressive.safe,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(v.sandboxName ?: "Sandbox", fontWeight = FontWeight.Bold)
                        v.category?.let {
                            Pill(it, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (v.malwareNames.isNotEmpty()) {
                        Text(v.malwareNames.joinToString(", "), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                    if (v.malwareClassification.isNotEmpty()) {
                        Text("Classification: ${v.malwareClassification.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ============================================================================
//  YARA
// ============================================================================
@Composable
private fun YaraCard(attr: ReportAttributes) {
    SectionCard(
        title = "Crowdsourced YARA",
        subtitle = "${attr.crowdsourcedYaraResults.size} rules matched",
        icon = Icons.Default.Security,
        accent = MaterialTheme.expressive.warning,
        help = Help.YARA
    ) {
        attr.crowdsourcedYaraResults.forEach { yara ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(yara.ruleName ?: "Rule", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    yara.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        yara.rulesetName?.let { Pill(it, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer) }
                        yara.author?.let {
                            Text("by $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
//  ENGINES
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EnginesHeader(
    total: Int,
    tally: VoteTally,
    /** Vetos und Verdachtsfälle zusammen. */
    flagged: Int,
    onlyDetections: Boolean,
    onToggle: (Boolean) -> Unit,
    showFilter: Boolean
) {
    val view = LocalView.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
        SectionHeader(
            title = "Engine results",
            subtitle = pluralStringResource(R.plurals.engines_vendors, total, total) + " · " + words().short(tally),
            icon = Icons.Default.Shield,
            accent = MaterialTheme.colorScheme.primary,
            help = Help.ENGINES
        )
        if (showFilter) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !onlyDetections,
                onClick = {
                    triggerHaptic(view, HapticType.CLICK)
                    onToggle(false)
                },
                label = { Text(stringResource(R.string.engines_all, total)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
            FilterChip(
                selected = onlyDetections,
                onClick = {
                    triggerHaptic(view, HapticType.CLICK)
                    onToggle(true)
                },
                label = { Text(stringResource(R.string.engines_flagged, flagged)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.expressive.dangerContainer,
                    selectedLabelColor = MaterialTheme.expressive.onDangerContainer
                )
            )
        }
    }
}

@Composable
private fun EngineRow(engine: EngineResult, e: ExpressiveColors, isLit: Boolean, onLit: () -> Unit) {
    val glow = remember { Animatable(0f) }
    if (isLit) LaunchedEffect(Unit) {
        glow.snapTo(1f)
        delay(900)
        glow.animateTo(0f, tween(500))
        onLit()
    }
    val isMalicious = engine.category == "malicious"
    val isSuspicious = engine.category == "suspicious"
    val (accent, container, icon) = when {
        isMalicious -> Triple(e.danger, e.dangerContainer.copy(alpha = 0.55f), Icons.Default.GppBad)
        isSuspicious -> Triple(e.warning, e.warningContainer.copy(alpha = 0.55f), Icons.Default.GppMaybe)
        engine.category == "harmless" || engine.category == "undetected" -> Triple(e.safe, MaterialTheme.colorScheme.surfaceContainerHigh, Icons.Default.CheckCircle)
        else -> Triple(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.surfaceContainerHigh, Icons.Default.Shield)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = container
    ) {
        Row(
            modifier = Modifier
                .drawBehind { if (glow.value > 0f) drawRect(accent, alpha = 0.45f * glow.value) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(engine.engineName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                Text(
                    words().engine(engine),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isMalicious || isSuspicious) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = if (engine.result != null) FontFamily.Monospace else FontFamily.Default
                )
            }
            engine.engineVersion?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ============================================================================
//  GENERISCHE JSON-DETAIL-LISTE (für variable Strukturen)
// ============================================================================
private const val JSON_MAX_DEPTH = 4
private const val JSON_MAX_KEYS = 100
private const val JSON_MAX_ARRAY = 30

@Composable
private fun JsonDetailList(obj: JsonObject, depth: Int = 0) {
    Column(
        modifier = Modifier.padding(start = (depth * 12).dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        obj.entries.take(JSON_MAX_KEYS).forEach { (key, value) ->
            JsonNode(prettifyKey(key), value, depth)
        }
        if (obj.size > JSON_MAX_KEYS) {
            KeyValueRow("", "+${obj.size - JSON_MAX_KEYS} more fields")
        }
    }
}

@Composable
private fun JsonNode(label: String, value: JsonElement, depth: Int) {
    when (value) {
        is JsonPrimitive -> KeyValueRow(label, value.content.ifBlank { "—" })
        is JsonArray -> {
            val primitives = value.mapNotNull { (it as? JsonPrimitive)?.content }
            when {
                value.isEmpty() -> KeyValueRow(label, "—")
                // Reines Werte-Array: kompakt in einer Zeile.
                primitives.size == value.size ->
                    KeyValueRow(label, primitives.take(12).joinToString(", ") + if (primitives.size > 12) " …" else "")
                depth < JSON_MAX_DEPTH -> {
                    JsonGroupLabel("$label (${value.size})")
                    Column(
                        modifier = Modifier.padding(start = ((depth + 1) * 12).dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        value.take(JSON_MAX_ARRAY).forEachIndexed { i, el ->
                            JsonNode("#${i + 1}", el, depth + 1)
                        }
                        if (value.size > JSON_MAX_ARRAY) KeyValueRow("", "+${value.size - JSON_MAX_ARRAY} more")
                    }
                }
                else -> KeyValueRow(label, "${value.size} entries")
            }
        }
        is JsonObject -> {
            if (value.isEmpty()) {
                KeyValueRow(label, "—")
            } else if (depth < JSON_MAX_DEPTH) {
                JsonGroupLabel(label)
                JsonDetailList(value, depth + 1)
            } else {
                KeyValueRow(label, "${value.size} fields")
            }
        }
    }
}

@Composable
private fun JsonGroupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold
    )
}

private fun prettifyKey(key: String): String =
    key.replace('_', ' ').replaceFirstChar { it.uppercase() }

// ============================================================================
//  VIRUSTOTAL-WEBBERICHT ÖFFNEN
// ============================================================================
private fun openVtReport(context: android.content.Context, report: FileReportResponse) {
    val type = report.data.type.ifBlank { "file" } // "file" oder "url"
    val webUrl = "https://www.virustotal.com/gui/$type/${report.data.id}"
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)))
    }
}

// ============================================================================
//  TEILEN
// ============================================================================
/** Der Bericht als Text. Dieselben Zahlen in beiden Sprachen. */
internal fun shareText(report: FileReportResponse, words: Words): String {
    val attr = report.data.attributes
    val stats = attr.lastAnalysisStats
    val verdict = words.verdict(stats.toTally())
    return buildString {
        appendLine("Veto: Analysis report")
        appendLine("Result: ${verdict.title}. ${listOfNotNull(verdict.headline, verdict.detail).joinToString(" ")}")
        appendLine("Engines: ${stats.malicious} malicious, ${stats.suspicious} suspicious, ${stats.total} in total")
        attr.url?.let { appendLine("URL: $it") }
        attr.meaningfulName?.let { appendLine("File: $it") }
        if (attr.url == null) appendLine("SHA-256: ${attr.sha256 ?: report.data.id}")
        attr.popularThreatClassification?.suggestedThreatLabel?.let { appendLine("Label: $it") }
    }
}

private fun shareReport(context: android.content.Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share report"))
}
