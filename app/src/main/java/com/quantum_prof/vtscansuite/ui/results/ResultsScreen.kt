// ui/results/ResultsScreen.kt
package com.quantum_prof.vtscansuite.ui.results

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.model.EngineResult
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.scan.Refresh
import com.quantum_prof.vtscansuite.share.ShareSheet
import com.quantum_prof.vtscansuite.ui.components.AppActions
import com.quantum_prof.vtscansuite.ui.components.BarTitle
import com.quantum_prof.vtscansuite.ui.components.ExpandableHeader
import com.quantum_prof.vtscansuite.ui.components.LocalShowHelp
import com.quantum_prof.vtscansuite.ui.components.Pill
import com.quantum_prof.vtscansuite.ui.components.SectionHeader
import com.quantum_prof.vtscansuite.ui.components.fadesOutAtTop
import com.quantum_prof.vtscansuite.ui.components.plainBarColors
import com.quantum_prof.vtscansuite.ui.components.votering.Ballot
import com.quantum_prof.vtscansuite.ui.components.votering.RingAnswer
import com.quantum_prof.vtscansuite.ui.components.votering.RingScrub
import com.quantum_prof.vtscansuite.ui.components.votering.RingTimeline
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.VoteMark
import com.quantum_prof.vtscansuite.ui.components.votering.VoteRing
import com.quantum_prof.vtscansuite.ui.components.votering.VoteRingDefaults
import com.quantum_prof.vtscansuite.ui.components.votering.VoteTally
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
import com.quantum_prof.vtscansuite.ui.components.votering.rememberRingScrub
import com.quantum_prof.vtscansuite.ui.components.votering.scrubbable
import com.quantum_prof.vtscansuite.ui.components.votering.toTally
import com.quantum_prof.vtscansuite.ui.theme.ExpressiveColors
import com.quantum_prof.vtscansuite.ui.theme.expressive
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
import com.quantum_prof.vtscansuite.ui.wording.VerdictText
import com.quantum_prof.vtscansuite.ui.wording.words
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

internal data class VerdictStyle(
    val answer: Color,
    val container: Color,
    val onContainer: Color
)

@Composable
internal fun verdictStyleFor(tally: VoteTally, e: ExpressiveColors): VerdictStyle {
    val scheme = MaterialTheme.colorScheme
    val neutral = scheme.surfaceContainerHigh
    // Nur ein Hauch: Auf einer satten Fläche stritten grüne Stimmen und rote Vetos miteinander.
    fun tinted(answer: Color, container: Color) = VerdictStyle(answer, lerp(neutral, container, 0.4f), scheme.onSurface)
    return when {
        tally.vetoes > 1 -> tinted(e.danger, e.dangerContainer)
        // Ein einzelnes Veto kann ein Fehlalarm sein: rot ist dann nur das Segment, nicht die Karte.
        tally.vetoes == 1 || tally.total == 0 -> VerdictStyle(scheme.onSurface, neutral, scheme.onSurface)
        tally.doubts > 0 -> tinted(e.warning, e.warningContainer)
        else -> tinted(e.safe, e.safeContainer)
    }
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
    installedApp: InstalledApp? = null,
    /** Name aus dem Scan, etwa der App. VirusTotal kennt oft nur „base.apk“. */
    label: String = ""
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
    // Anzeigemodus: Quick (Wesentliches) vs. Detailed (ALLE API-Infos). Quick ist der Default.
    var detailed by rememberSaveable { mutableStateOf(false) }

    // Bei vielen Einwänden stehen zuerst nur einige da, alle übrigen Engines sind zugeklappt.
    var allObjections by rememberSaveable { mutableStateOf(false) }
    var showOthers by rememberSaveable { mutableStateOf(false) }

    // Alle Roh-Felder, die keinen eigenen Platz haben. So fehlt in „Detailed“ garantiert nichts.
    val extraAttributes = remember(report.data.attributesRaw) {
        JsonObject(report.data.attributesRaw.filterKeys { it !in HANDLED_ATTR_KEYS })
    }
    val present = ReportView(
        isDetailed = detailed,
        isInstalled = installedApp != null,
        showCommunity = showCommunity,
        hasWebsite = domainInfo is DomainInfo.Ready,
        hasExtra = extraAttributes.isNotEmpty(),
        allObjections = allObjections,
        showOthers = showOthers
    )
    val viewNow = rememberUpdatedState(present)
    val rows = remember(attr, present) { reportRows(attr, present) }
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
            // Der Einwand kann hinter „Show all“ liegen.
            allObjections = true
            val target = reportRows(attr, viewNow.value.copy(allObjections = true))
            val row = target.indexOfFirst { it.engine?.engineName == engine }
            if (row >= 0) scope.launch {
                triggerHaptic(view, HapticType.CLICK)
                // Erst wenn die Liste aufgeklappt ist, stimmen ihre Zeilen mit denen hier überein.
                snapshotFlow { list.layoutInfo.totalItemsCount }.first { it >= target.size }
                list.animateScrollToItem(row, -list.layoutInfo.viewportSize.height / 3)
                litEngine = null
                litEngine = engine
            }
        },
        openLabel = stringResource(R.string.ring_a11y_show),
        verdict = text.title
    ).takeIf { canScrub }
    val hop = remember { Animatable(0f) }
    var isSharing by rememberSaveable { mutableStateOf(false) }
    if (isSharing) ShareSheet(report, label, onDismiss = { isSharing = false })

    val hint = rememberSaveable { showRingHint }
    if (hint && canScrub) LaunchedEffect(Unit) { onRingHintShown() }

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
                        if (!isSaved) scope.launch {
                            hop.animateTo(1f, tween(120))
                            hop.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                        }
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
                        isSharing = true
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
                    }
                },
                colors = plainBarColors()
            )
        }
    ) { innerPadding ->
        CompositionLocalProvider(LocalShowHelp provides showHelp) {
        LazyColumn(
            state = list,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .fadesOutAtTop(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
        ) {
            items(rows, key = { it.key }, contentType = { if (it.engine != null) "engine" else it.part }) { row ->
                val engine = row.engine
                // Engines rücken zusammen: Sie gehören zu der Zeile darüber.
                val gap = Modifier.padding(top = if (engine != null) 8.dp else 16.dp)
                if (row.part == ReportPart.MODE) return@items Box(gap) { ReportModeToggle(detailed) { detailed = it } }
                if (row.part == ReportPart.VERDICT) return@items Box(gap) {
                    VerdictHero(
                        style, text, ballots, tally, attr.popularThreatClassification?.suggestedThreatLabel, reveal,
                        ringModifier = ringModifier,
                        scrub = scrub,
                        hop = { hop.value },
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
                Box(gap.appearsWith(reveal)) {
                    if (engine != null) EngineRow(engine, isLit = litEngine == engine.engineName, detailed) { litEngine = null }
                    else when (row.part) {
                        ReportPart.IMITATION -> ImitationCard(imitationsOf(attr.targetedBrand))
                        ReportPart.INSTALLED -> installedApp?.let { InstalledAppCard(it, tally) }
                        ReportPart.OBJECTIONS -> ObjectionsHeader(tally)
                        ReportPart.SHOW_ALL -> ShowAllButton(tally.vetoes + tally.doubts) { allObjections = true }
                        ReportPart.VOTES -> VotesCard(stats, detailed)
                        ReportPart.OTHERS -> ExpandableHeader(
                            title = othersTitle(byName.size, tally.vetoes + tally.doubts),
                            icon = Icons.Default.Shield,
                            isExpanded = showOthers,
                            onToggle = { showOthers = !showOthers }
                        )
                        ReportPart.THREAT -> attr.popularThreatClassification?.let { ThreatCard(it) }
                        ReportPart.SUBJECT -> SubjectCard(attr, label, installedApp, domainInfo)
                        ReportPart.HISTORY -> HistoryCard(attr, showCommunity, detailed)
                        ReportPart.COMMENTS -> CommentsCard(comments, onLoadComments)
                        ReportPart.FILE -> FileGroup(attr)
                        ReportPart.LINK -> LinkGroup(attr)
                        ReportPart.WEBSITE -> (domainInfo as? DomainInfo.Ready)?.let { WebsiteGroup(it) }
                        ReportPart.ANDROID -> attr.androguard?.let { AndroidGroup(it) }
                        ReportPart.BEHAVIOR -> BehaviorGroup(attr)
                        ReportPart.FINGERPRINTS -> FingerprintGroup(attr, report.data.id)
                        ReportPart.EXTRA -> ExtraGroup(extraAttributes)
                        ReportPart.BROWSER -> BrowserButton { openVtReport(context, report) }
                        ReportPart.MODE, ReportPart.VERDICT -> Unit
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun BrowserButton(onClick: () -> Unit) {
    val view = LocalView.current
    FilledTonalButton(
        onClick = {
            triggerHaptic(view, HapticType.CLICK)
            onClick()
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("View full report on VirusTotal")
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
    hop: () -> Float = { 0f },
    engineAt: (Int) -> EngineResult? = { null },
    /** Eine leise Zeile ganz unten in der Karte. */
    note: String? = null,
    isNoteVisible: Boolean = true
) {
    val neutral = MaterialTheme.colorScheme.surfaceContainerHigh
    val onNeutral = MaterialTheme.colorScheme.onSurface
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
            hop = hop,
            growsFromMini = true,
            time = reveal.time,
            castColor = onNeutral.copy(alpha = 0.45f),
            // Jede Stimme hat immer ihre eigene Farbe, ob mit oder ohne Vetos daneben.
            colors = VoteRingDefaults.engines(
                abstained = style.onContainer.copy(alpha = 0.6f),
                open = onNeutral.copy(alpha = 0.45f)
            )
        ) {
            val engine = scrub?.seat?.takeIf { it >= 0 }?.let(engineAt)
            if (engine != null) SeatAnswer(engine, style.onContainer)
            else RingAnswer(
                text.answer,
                style.answer,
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
            words().advice(tally)?.let {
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
                        text = words().knownAs(threatLabel),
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
                color = Vote.of(engine.category).let { vote ->
                    if (vote == Vote.ABSTAINED) color.copy(alpha = 0.82f)
                    // Schrift braucht mehr Kontrast als eine Fläche: Beide Grün teilen sich das kräftige.
                    else VoteRingDefaults.engines().of(if (vote == Vote.UNDETECTED) Vote.CLEAR else vote)
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Erscheint mit dem Urteil: Die Zahlen darunter dürfen es nicht vorwegnehmen. */
private fun Modifier.appearsWith(reveal: VerdictReveal): Modifier = graphicsLayer {
    val shown = reveal.verdict()
    // In der Stille unsichtbar vorzeichnen: Sonst geschieht das erste Zeichnen genau beim
    // Urteil und verschluckt dessen Bilder.
    alpha = if (reveal.time() < RingTimeline.QUIET) 0.004f else shown
    translationY = (1f - shown) * 16.dp.toPx()
}

// ============================================================================
//  ENGINES
// ============================================================================
@Composable
private fun ObjectionsHeader(tally: VoteTally) = SectionHeader(
    title = words().objectionsTitle,
    subtitle = words().objectionsText(tally),
    icon = Icons.Default.Gavel,
    help = stringResource(R.string.report_objections_help)
)

@Composable
private fun ShowAllButton(count: Int, onClick: () -> Unit) {
    val view = LocalView.current
    TextButton(
        onClick = {
            triggerHaptic(view, HapticType.CLICK)
            onClick()
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text(stringResource(R.string.report_show_all, count)) }
}

@Composable
private fun othersTitle(engines: Int, raised: Int): String =
    if (raised == 0) stringResource(R.string.engines_all, engines)
    else pluralStringResource(R.plurals.engines_others, engines - raised, engines - raised)

@Composable
private fun EngineRow(engine: EngineResult, isLit: Boolean, detailed: Boolean, onLit: () -> Unit) {
    val e = MaterialTheme.expressive
    val glow = remember { Animatable(0f) }
    if (isLit) LaunchedEffect(Unit) {
        glow.snapTo(1f)
        delay(900)
        glow.animateTo(0f, tween(500))
        onLit()
    }
    val vote = Vote.of(engine.category)
    val accent = VoteRingDefaults.engines().of(vote)
    val plain = MaterialTheme.colorScheme.surfaceContainerLow

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = when (vote) {
            Vote.VETO -> e.dangerContainer.copy(alpha = 0.55f)
            Vote.DOUBT -> e.warningContainer.copy(alpha = 0.55f)
            else -> plain
        }
    ) {
        Row(
            modifier = Modifier
                .drawBehind { if (glow.value > 0f) drawRect(accent, alpha = 0.45f * glow.value) }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            VoteMark(vote)
            Column(modifier = Modifier.weight(1f)) {
                Text(engine.engineName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                Text(
                    // Lange Namen an ihren Trennzeichen umbrechen, nicht mitten im Wort.
                    words().engine(engine).replace(Regex("[./:_]"), "$0\u200B"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (vote.isRaised) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // Der Stand der Engine, etwa „20260102“: nur für Kenner.
            if (detailed) engine.engineVersion?.let { Quiet(it) }
        }
    }
}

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
