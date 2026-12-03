// ui/dashboard/DashboardScreen.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import androidx.compose.ui.res.stringResource
import android.content.ActivityNotFoundException
import android.content.Context
import android.widget.Toast
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.graphics.drawable.toBitmap
import com.quantum_prof.vtscansuite.data.model.AppScanOutcome
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.scan.BulkCheckText
import com.quantum_prof.vtscansuite.scan.ErrorText
import com.quantum_prof.vtscansuite.scan.asTextSource
import com.quantum_prof.vtscansuite.ui.adaptive.confirmHint
import com.quantum_prof.vtscansuite.ui.adaptive.dpadEscape
import com.quantum_prof.vtscansuite.ui.adaptive.rememberTextEntryState
import com.quantum_prof.vtscansuite.ui.adaptive.textEntry
import androidx.compose.ui.res.pluralStringResource
import com.quantum_prof.vtscansuite.ui.adaptive.focusRing
import com.quantum_prof.vtscansuite.ui.adaptive.rememberAdaptiveInfo
import com.quantum_prof.vtscansuite.scan.UploadCandidate
import com.quantum_prof.vtscansuite.scan.UploadQueueState
import com.quantum_prof.vtscansuite.scan.StopReason
import com.quantum_prof.vtscansuite.ui.components.Pill
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.SavedScan
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.ui.components.ExpressiveProgressBar
import com.quantum_prof.vtscansuite.ui.components.GradientButton
import com.quantum_prof.vtscansuite.ui.components.StaggeredReveal
import com.quantum_prof.vtscansuite.ui.theme.CookieShape
import com.quantum_prof.vtscansuite.ui.theme.auroraBrush
import com.quantum_prof.vtscansuite.ui.theme.expressive
import com.quantum_prof.vtscansuite.ui.theme.fadeThrough
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.VT_API_KEY_URL
import com.quantum_prof.vtscansuite.ui.util.formatEpochSeconds
import com.quantum_prof.vtscansuite.ui.util.formatFileSize
import com.quantum_prof.vtscansuite.ui.util.openUrl
import com.quantum_prof.vtscansuite.ui.util.pressScale
import com.quantum_prof.vtscansuite.ui.util.scaleOnPress
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
import kotlinx.coroutines.delay
import java.util.Locale

enum class DashboardSubScreen {
    Home,
    UrlScan,
    CustomFileScan,
    InstalledApps,
    SavedScans,
    Settings,
    UploadReview
}

/**
 * Der Zustand der Startseite, der eine Reise zur Ergebnisansicht und zurück überstehen muss:
 * welcher Unterbildschirm offen ist, Suchtext, Filter und die Scrollposition der Liste.
 *
 * Wer ihn über dem Bildschirmwechsel anlegt ([rememberDashboardViewState] in der Activity),
 * behält ihn, auch wenn [DashboardScreen] zwischendurch aus der Komposition verschwindet.
 * Bis auf die Scrollposition überlebt er auch das Neuerzeugen der Activity.
 */
@Stable
class DashboardViewState internal constructor(
    val screenState: MutableState<DashboardSubScreen>,
    val searchQueryState: MutableState<String>,
    val filterState: MutableState<AppFilter>,
    val appListState: LazyListState,
    /** Die Startseiten-Karte, über die zuletzt ein Bereich geöffnet wurde ([HomeCards]). */
    val lastHomeCardState: MutableState<Int>
)

/** Wohin "Zurück" von einem Unterbildschirm führt. */
private fun backTarget(screen: DashboardSubScreen): DashboardSubScreen =
    if (screen == DashboardSubScreen.UploadReview) DashboardSubScreen.InstalledApps
    else DashboardSubScreen.Home

@Composable
fun rememberDashboardViewState(): DashboardViewState {
    val screen = rememberSaveable { mutableStateOf(DashboardSubScreen.Home) }
    val query = rememberSaveable { mutableStateOf("") }
    val filter = rememberSaveable { mutableStateOf(AppFilter.ALL) }
    val listState = rememberLazyListState()
    val lastCard = rememberSaveable { mutableIntStateOf(HomeCards.NONE) }
    return remember(screen, query, filter, listState, lastCard) {
        DashboardViewState(screen, query, filter, listState, lastCard)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardState,
    appList: AppListState,
    apiKeySaved: Boolean,
    savedScans: List<SavedScan>,
    onAppSelected: (InstalledApp) -> Unit,
    onManualScan: (String) -> Unit,
    onCustomFileSelected: (Uri) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onOpenSavedScan: (SavedScan) -> Unit,
    onDeleteSavedScan: (SavedScan) -> Unit,
    onNavigateToResults: (FileReportResponse, String) -> Unit,
    onDismissError: () -> Unit,
    showHelp: Boolean,
    onSetShowHelp: (Boolean) -> Unit,
    /** Gibt den Upload genau dieser einen Datei frei. */
    onConfirmUpload: () -> Unit = {},
    /** Bricht den Scan ab, ohne die Datei hochzuladen. */
    onDeclineUpload: () -> Unit = {},
    /** Ob vor jedem Upload zurückgefragt wird (Einstellung). */
    askBeforeUpload: Boolean = true,
    onSetAskBeforeUpload: (Boolean) -> Unit = {},
    hideWebApks: Boolean = true,
    onSetHideWebApks: (Boolean) -> Unit = {},
    webApkCount: Int = 0,
    loadIcon: suspend (String) -> ImageBitmap? = { null },
    /** Gemerkte Hash-Ergebnisse der installierten Apps. */
    appRecords: Map<String, AppScanRecord> = emptyMap(),
    bulkCheck: BulkCheckState = BulkCheckState.Idle,
    requestsUsedToday: Int = 0,
    showSystemApps: Boolean = false,
    onSetShowSystemApps: (Boolean) -> Unit = {},
    onCheckAllHashes: () -> Unit = {},
    onCancelBulkCheck: () -> Unit = {},
    onAcknowledgeBulkCheck: () -> Unit = {},
    onRefreshApps: () -> Unit = {},
    uploadCandidates: List<UploadCandidate> = emptyList(),
    uploadState: UploadQueueState = UploadQueueState.Idle,
    onStartUpload: (Set<String>) -> Unit = {},
    onCancelUpload: () -> Unit = {},
    onResumeUpload: () -> Unit = {},
    onAcknowledgeUpload: () -> Unit = {},
    viewState: DashboardViewState = rememberDashboardViewState()
) {
    val view = LocalView.current
    // Tablets und Fernseher bekommen eine Navigationsleiste und einen begrenzten Inhaltsbereich.
    val adaptive = rememberAdaptiveInfo()
    // Ziel für "Rechts" aus der Navigationsleiste: der Inhalt des aktuellen Bereichs.
    val contentFocus = remember { FocusRequester() }
    var currentScreen by viewState.screenState
    // Fokus nach einem Wechsel: in den neuen Bereich (Karte geöffnet) oder zurück auf die Karte.
    var focusContentAfterSwitch by remember { mutableStateOf(false) }
    val inputModeManager = LocalInputModeManager.current
    var restoreHomeCard by remember { mutableIntStateOf(HomeCards.NONE) }
    fun goBack() {
        val destination = backTarget(currentScreen)
        restoreHomeCard = HomeCards.restoreTarget(destination, viewState.lastHomeCardState.value)
        currentScreen = destination
    }
    var contentHasFocus by remember { mutableStateOf(false) }
    LaunchedEffect(currentScreen) {
        if (focusContentAfterSwitch) {
            delay(HomeCards.FOCUS_AFTER_TRANSITION_MS)
            // Nur ohne Touch fokussierbar; auf dem Telefon passiert hier deshalb nichts.
            // Der neue Bereich ist beim ersten Versuch nicht immer schon platziert, und der Fokus
            // der verschwundenen Karte fällt sonst auf die Navigationsleiste: kurz nachfassen.
            for (attempt in 0 until HomeCards.FOCUS_ATTEMPTS) {
                runCatching { contentFocus.requestFocus() }
                delay(HomeCards.FOCUS_RETRY_MS)
                if (contentHasFocus) break
            }
            focusContentAfterSwitch = false
        }
    }

    // Systemzurück auf einem Unterbildschirm -> zurück zur Startseite (App nicht schließen)
    BackHandler(enabled = currentScreen != DashboardSubScreen.Home) {
        triggerHaptic(view, HapticType.CLICK)
        goBack()
    }

    // Auslöser für den Sammellauf: eingeklappt, ausgeklappt, und dann die Rückfrage.
    var bulkActionExpanded by remember { mutableStateOf(false) }
    var showRunWarning by remember { mutableStateOf(false) }
    LaunchedEffect(bulkActionExpanded) {
        if (bulkActionExpanded) {
            delay(12_000)
            bulkActionExpanded = false
        }
    }
    // Verlässt man den App Scanner, hat der Auslöser dort nichts mehr zu suchen.
    LaunchedEffect(currentScreen) {
        if (currentScreen != DashboardSubScreen.InstalledApps) bulkActionExpanded = false
    }

    val pendingAppCount = remember(appList, appRecords) {
        appList.appsOrEmpty.count { app ->
            !app.isSystem &&
                appRecords[app.packageName]?.matches(app.versionCode, app.apkSize) != true
        }
    }

    // Steuert, ob das Vollbild-Overlay angezeigt oder der Scan im Hintergrund läuft
    var backgrounded by remember { mutableStateOf(false) }
    // Bei jedem neuen Scan (neue Startzeit) das Overlay wieder einblenden
    LaunchedEffect((state as? DashboardState.Loading)?.startedAt) {
        if (state is DashboardState.Loading) backgrounded = false
    }

    // Navigationstrigger bei erfolgreichem Scan-Durchlauf
    LaunchedEffect(state) {
        if (state is DashboardState.Success) {
            onNavigateToResults(state.report, state.label)
        }
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .padding(adaptive.safeAreaPadding())
                .padding(start = if (adaptive.useNavigationRail) navigationRailWidth() else 0.dp)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CenterAlignedTopAppBar(
                    scrollBehavior = scrollBehavior,
                    title = {
                        Text(
                            when (currentScreen) {
                                DashboardSubScreen.Home -> "Veto"
                                DashboardSubScreen.UrlScan -> stringResource(R.string.title_link_scanner)
                                DashboardSubScreen.CustomFileScan -> stringResource(R.string.title_file_scanner)
                                DashboardSubScreen.InstalledApps -> stringResource(R.string.title_app_scanner)
                                DashboardSubScreen.SavedScans -> stringResource(R.string.title_saved_scans)
                                DashboardSubScreen.Settings -> stringResource(R.string.nav_settings)
                                DashboardSubScreen.UploadReview -> stringResource(R.string.title_upload_unknown)
                            },
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        if (currentScreen != DashboardSubScreen.Home && !adaptive.useNavigationRail) {
                            IconButton(onClick = {
                                triggerHaptic(view, HapticType.CLICK)
                                goBack()
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                            }
                        }
                    },
                    actions = {
                        if (currentScreen == DashboardSubScreen.Home) {
                            IconButton(onClick = {
                                triggerHaptic(view, HapticType.CLICK)
                                currentScreen = DashboardSubScreen.Settings
                            }) {
                                Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.nav_settings))
                            }
                        }
                        if (currentScreen == DashboardSubScreen.InstalledApps && uploadState !is UploadQueueState.Running) {
                            // Erster Tipp klappt die Beschriftung aus und erklärt damit, was
                            // passiert; der zweite öffnet die Rückfrage. In der Leiste, damit
                            // weder Kopfzeile noch Liste verdeckt werden.
                            BulkRunAction(
                                expanded = bulkActionExpanded,
                                onClick = {
                                    triggerHaptic(view, HapticType.CLICK)
                                    if (bulkActionExpanded) {
                                        bulkActionExpanded = false
                                        showRunWarning = true
                                    } else {
                                        bulkActionExpanded = true
                                    }
                                }
                            )
                        }
                    },
                )
            }
        ) { innerPadding ->
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = { fadeThrough() },
                label = "subScreenNav",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = adaptive.contentSidePaddingDp.dp)
                    .focusRequester(contentFocus)
                    .onFocusChanged { contentHasFocus = it.hasFocus }
                    .focusGroup()
            ) { screen ->
                // Navigations-Routing für Sub-Screens
                when (screen) {
                    DashboardSubScreen.Home -> HomeScreen(
                        columns = adaptive.homeColumns,
                        apiKeySaved = apiKeySaved,
                        savedCount = savedScans.size,
                        requestsUsedToday = requestsUsedToday,
                        onNavigateTo = { screen ->
                            HomeCards.indexOf(screen).takeIf { it != HomeCards.NONE }?.let {
                                viewState.lastHomeCardState.value = it
                                // Nur mit Fernbedienung/Tastatur: bei Touch würde ein Suchfeld den
                                // Fokus bekommen und die Bildschirmtastatur ungefragt öffnen.
                                focusContentAfterSwitch = inputModeManager.inputMode == InputMode.Keyboard
                            }
                            currentScreen = screen
                        },
                        focusCard = restoreHomeCard,
                        onFocusCardDone = { restoreHomeCard = HomeCards.NONE }
                    )
                    DashboardSubScreen.UrlScan -> UrlScanScreen(
                        apiKeySaved = apiKeySaved,
                        onScan = { onManualScan(it) }
                    )
                    DashboardSubScreen.CustomFileScan -> CustomFileScanScreen(
                        apiKeySaved = apiKeySaved,
                        onFileSelected = { onCustomFileSelected(it) }
                    )
                    DashboardSubScreen.InstalledApps -> InstalledAppsScreen(
                        appList = appList,
                        apiKeySaved = apiKeySaved,
                        onAppSelected = { onAppSelected(it) },
                        loadIcon = loadIcon,
                        records = appRecords,
                        bulkCheck = bulkCheck,
                        requestsUsedToday = requestsUsedToday,
                        showSystemApps = showSystemApps,
                        onSetShowSystemApps = onSetShowSystemApps,
                        onRequestBulkRun = { showRunWarning = true },
                        onCancelBulkCheck = onCancelBulkCheck,
                        onAcknowledgeBulkCheck = onAcknowledgeBulkCheck,
                        onRefreshApps = onRefreshApps,
                        uploadCandidateCount = uploadCandidates.size,
                        onOpenUploadReview = { currentScreen = DashboardSubScreen.UploadReview },
                        viewState = viewState
                    )
                    DashboardSubScreen.UploadReview -> UploadReviewScreen(
                        candidates = uploadCandidates,
                        state = uploadState,
                        hashCheckRunning = bulkCheck is BulkCheckState.Running,
                        onStart = onStartUpload,
                        onCancel = onCancelUpload,
                        onResume = onResumeUpload,
                        onAcknowledge = onAcknowledgeUpload
                    )
                    DashboardSubScreen.SavedScans -> SavedScansScreen(
                        savedScans = savedScans,
                        apiKeySaved = apiKeySaved,
                        onOpenSavedScan = { onOpenSavedScan(it) },
                        onDeleteSavedScan = { onDeleteSavedScan(it) }
                    )
                    DashboardSubScreen.Settings -> SettingsScreen(
                        apiKeySaved = apiKeySaved,
                        onSaveApiKey = {
                            onSaveApiKey(it)
                            triggerHaptic(view, HapticType.SUCCESS)
                        },
                        showHelp = showHelp,
                        onSetShowHelp = onSetShowHelp,
                        askBeforeUpload = askBeforeUpload,
                        onSetAskBeforeUpload = onSetAskBeforeUpload,
                        hideWebApks = hideWebApks,
                        onSetHideWebApks = onSetHideWebApks,
                        webApkCount = webApkCount
                    )
                }
            }
        }

        if (adaptive.useNavigationRail) {
            AppNavigationRail(
                selected = currentScreen,
                onSelect = { currentScreen = it },
                contentFocus = contentFocus,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(adaptive.safeAreaPadding())
            )
        }
        // 1. SATISFYING FULL SCREEN LOADING OVERLAY
        AnimatedVisibility(
            visible = state is DashboardState.Loading && !backgrounded,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f)
        ) {
            val loading = state as? DashboardState.Loading
            ScanningOverlay(
                loading = loading,
                onRunInBackground = { backgrounded = true }
            )
        }

        // 1b. Minimierter Hinweis, während der Scan im Hintergrund weiterläuft
        AnimatedVisibility(
            visible = state is DashboardState.Loading && backgrounded,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                onClick = {
                    triggerHaptic(view, HapticType.CLICK)
                    backgrounded = false
                },
                modifier = Modifier.padding(20.dp),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        stringResource(R.string.dash_scanning_background),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // 2b. SAMMELLAUF-RÜCKFRAGE: was er kostet, wie lange er dauert, und dass dabei
        // nur Hashes das Gerät verlassen.
        if (showRunWarning) {
            BulkRunWarningDialog(
                pendingApps = pendingAppCount,
                estimateMinutes = ((pendingAppCount * ApiBudgetRepository.MIN_INTERVAL_MS) / 60_000L).toInt(),
                remainingRequests = ApiBudgetRepository.remaining(requestsUsedToday),
                apiKeySaved = apiKeySaved,
                onConfirm = {
                    showRunWarning = false
                    onCheckAllHashes()
                },
                onDismiss = { showRunWarning = false }
            )
        }

        // 2a. UPLOAD-RÜCKFRAGE: VirusTotal kennt die Datei nicht. Ohne ausdrückliche
        // Zustimmung verlässt sie das Gerät nicht – bei APKs fremder Entwickler ist das
        // nicht nur Privatsache, sondern auch eine Frage der Rechte.
        if (state is DashboardState.UploadConsent) {
            val sizeText = formatFileSize(state.sizeBytes)
            AlertDialog(
                onDismissRequest = {
                    triggerHaptic(view, HapticType.CLICK)
                    onDeclineUpload()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = { Text(stringResource(R.string.dash_consent_title)) },
                text = {
                    Text(
                        buildString {
                            append(
                                stringResource(
                                    R.string.dash_consent_body,
                                    state.label.ifBlank { stringResource(R.string.dash_consent_this_file) },
                                    sizeText
                                )
                            )
                            append("\n\n")
                            if (state.isInstalledApp) {
                                append(stringResource(R.string.dash_consent_app_owner))
                                append(" ")
                            }
                            append(stringResource(R.string.dash_consent_shared))
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            triggerHaptic(view, HapticType.CLICK)
                            onConfirmUpload()
                        }
                    ) { Text(stringResource(R.string.dash_consent_upload)) }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            triggerHaptic(view, HapticType.CLICK)
                            onDeclineUpload()
                        }
                    ) { Text(stringResource(R.string.dash_consent_decline)) }
                },
                shape = MaterialTheme.shapes.extraLarge
            )
        }

        // 2. ERROR STATE DIALOG (Sehr sauber & abfangbar)
        if (state is DashboardState.Error) {
            val isRateLimit = state.isRateLimit
            AlertDialog(
                onDismissRequest = {
                    triggerHaptic(view, HapticType.CLICK)
                    onDismissError()
                },
                confirmButton = {
                    Button(
                        onClick = {
                            triggerHaptic(view, HapticType.CLICK)
                            onDismissError()
                        }
                    ) {
                        Text(if (isRateLimit) stringResource(R.string.dash_rate_wait) else stringResource(R.string.common_got_it))
                    }
                },
                icon = {
                    Icon(
                        imageVector = if (isRateLimit) Icons.Default.HourglassTop else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isRateLimit) MaterialTheme.expressive.warning else MaterialTheme.colorScheme.error
                    )
                },
                title = {
                    Text(
                        if (isRateLimit) stringResource(R.string.dash_rate_title) else stringResource(R.string.dash_scan_failed),
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        ErrorText.localize(LocalContext.current.asTextSource(), state.errorMsg),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                shape = MaterialTheme.shapes.extraLarge
            )
        }
    }
}

// ====================================================================================
// SCANNING OVERLAY (mit Zeitschätzung & Hintergrund-Option)
// ====================================================================================
@Composable
private fun ScanningOverlay(
    loading: DashboardState.Loading?,
    onRunInBackground: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(enabled = false) {}, // Interaktionen blockieren
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .padding(32.dp)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                val infinite = rememberInfiniteTransition(label = "scanGlow")
                val pulse by infinite.animateFloat(
                    initialValue = 0.85f, targetValue = 1.12f,
                    animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
                    label = "pulse"
                )
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            // graphicsLayer statt scale(): animierter Wert wird erst in der
                            // Draw-Phase gelesen → keine Recomposition/Relayout pro Frame
                            .graphicsLayer { scaleX = pulse; scaleY = pulse }
                            .clip(CookieShape(scallops = 12, amplitude = 0.06f))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                    )
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Text(
                    text = loading?.phase?.let { phaseMessage(it) } ?: stringResource(R.string.dash_working),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Tickender Timer für die verstrichene Zeit
                var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
                LaunchedEffect(loading?.startedAt) {
                    while (true) {
                        nowMs = System.currentTimeMillis()
                        delay(1000)
                    }
                }
                val startedAt = loading?.startedAt?.takeIf { it > 0 } ?: nowMs
                val elapsedSec = ((nowMs - startedAt) / 1000).coerceAtLeast(0)
                val mmss = String.format(Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60)

                // M3 Fortschrittsbalken: determiniert beim Upload, sonst gleitend
                ExpressiveProgressBar(progress = loading?.progress)

                Text(
                    text = loading?.progress?.let { stringResource(R.string.dash_overlay_uploaded, mmss, (it * 100).toInt()) }
                        ?: stringResource(R.string.dash_overlay_eta, mmss, estimateText(loading?.phase, elapsedSec)),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.dash_overlay_note),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilledTonalButton(
                    onClick = onRunInBackground,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.dash_run_background), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Grobe, ehrliche Zeitschätzung je nach Phase. */
/** Was gerade passiert, für die Ladeanzeige. Aus der Phase abgeleitet, damit es übersetzbar ist. */
@Composable
private fun phaseMessage(phase: ScanPhase): String = stringResource(
    when (phase) {
        ScanPhase.CHECKING -> R.string.phase_checking
        ScanPhase.UPLOADING -> R.string.phase_uploading
        ScanPhase.SUBMITTING -> R.string.phase_submitting
        ScanPhase.ANALYZING -> R.string.phase_analyzing
        ScanPhase.FETCHING -> R.string.phase_fetching
    }
)

@Composable
private fun estimateText(phase: ScanPhase?, elapsedSec: Long): String = when (phase) {
    ScanPhase.UPLOADING -> stringResource(R.string.eta_uploading)
    ScanPhase.SUBMITTING -> stringResource(R.string.eta_submitting)
    ScanPhase.ANALYZING ->
        if (elapsedSec < 120) stringResource(R.string.eta_up_to_2)
        else stringResource(R.string.eta_still)
    ScanPhase.FETCHING -> stringResource(R.string.eta_almost)
    else -> stringResource(R.string.eta_checking)
}

// ====================================================================================
// SUB-SCREEN 1: HOMEPAGE (Satisfying Grid & Overview)
// ====================================================================================
@Composable
fun HomeScreen(
    /** Spalten der Menükarten: eine auf dem Telefon, zwei auf breiten Fenstern. */
    columns: Int = 1,
    apiKeySaved: Boolean,
    savedCount: Int,
    /** Heute verbrauchte VirusTotal-Anfragen, lokal mitgezählt. */
    requestsUsedToday: Int = 0,
    /** Karte, die beim Erscheinen den Fokus bekommt ([HomeCards]), sonst [HomeCards.NONE]. */
    focusCard: Int = HomeCards.NONE,
    onFocusCardDone: () -> Unit = {},
    onNavigateTo: (DashboardSubScreen) -> Unit
) {
    val view = LocalView.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Status Card mit lebendigem "Aurora"-Verlauf
        val statusGradient = if (apiKeySaved) {
            auroraBrush()
        } else {
            Brush.linearGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.error,
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                )
            )
        }
        val onGradient = if (apiKeySaved) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Box(modifier = Modifier.fillMaxWidth().background(statusGradient)) {
                // Dekoratives Cookie-Siegel im Hintergrund
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 8.dp)
                        .size(120.dp)
                        .clip(CookieShape(scallops = 12, amplitude = 0.06f))
                        .background(onGradient.copy(alpha = 0.10f))
                )
                Row(
                    modifier = Modifier.padding(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(onGradient.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (apiKeySaved) Icons.Default.VerifiedUser else Icons.Default.Key,
                            contentDescription = null,
                            tint = onGradient,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (apiKeySaved) stringResource(R.string.home_ready) else stringResource(R.string.home_key_required),
                            color = onGradient,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp
                        )
                        Text(
                            text = if (apiKeySaved) {
                                stringResource(R.string.home_ready_body)
                            } else {
                                stringResource(R.string.home_key_required_body)
                            },
                            color = onGradient.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        // Das Tageskontingent gehört dorthin, wo man vor dem Scannen hinschaut.
                        if (apiKeySaved) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = onGradient.copy(alpha = 0.18f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.HourglassTop,
                                        contentDescription = null,
                                        tint = onGradient,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        stringResource(R.string.dash_requests_today, requestsUsedToday, ApiBudgetRepository.DAILY_LIMIT),
                                        color = onGradient,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Text(
            stringResource(R.string.home_scan_methods),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp)
        )

        // Die vier Menükarten. Auf breiten Fenstern stehen sie in Zeilen zu [columns] Karten.
        val menuCards = listOf<@Composable (Modifier) -> Unit>(
            { cardModifier ->
                HomeMenuCard(
                    title = stringResource(R.string.home_url_title),
                    subtitle = stringResource(R.string.home_url_sub),
                    icon = Icons.Default.TravelExplore,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = { onNavigateTo(DashboardSubScreen.UrlScan) },
                    modifier = cardModifier
                )
            },
            { cardModifier ->
                HomeMenuCard(
                    title = stringResource(R.string.home_file_title),
                    subtitle = stringResource(R.string.home_file_sub),
                    icon = Icons.Default.Description,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = { onNavigateTo(DashboardSubScreen.CustomFileScan) },
                    modifier = cardModifier
                )
            },
            { cardModifier ->
                HomeMenuCard(
                    title = stringResource(R.string.home_apps_title),
                    subtitle = stringResource(R.string.home_apps_sub),
                    icon = Icons.Default.Android,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = { onNavigateTo(DashboardSubScreen.InstalledApps) },
                    modifier = cardModifier
                )
            },
            { cardModifier ->
                HomeMenuCard(
                    title = stringResource(R.string.home_saved_title),
                    subtitle = if (savedCount > 0) stringResource(R.string.dash_saved_count, savedCount) else stringResource(R.string.dash_saved_empty),
                    icon = Icons.Default.Bookmark,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = { onNavigateTo(DashboardSubScreen.SavedScans) },
                    modifier = cardModifier
                )
            }
        )
        val cardFocus = remember { List(menuCards.size) { FocusRequester() } }
        LaunchedEffect(focusCard) {
            if (focusCard in cardFocus.indices) {
                delay(HomeCards.FOCUS_AFTER_TRANSITION_MS)
                runCatching { cardFocus[focusCard].requestFocus() }
                onFocusCardDone()
            }
        }
        if (columns <= 1) {
            menuCards.forEachIndexed { i, card -> card(Modifier.fillMaxWidth().focusRequester(cardFocus[i])) }
        } else {
            menuCards.chunked(columns).forEachIndexed { rowIndex, rowCards ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    rowCards.forEachIndexed { i, card ->
                        card(Modifier.weight(1f).fillMaxHeight().focusRequester(cardFocus[rowIndex * columns + i]))
                    }
                    // Eine unvollständige letzte Zeile hält die Kartenbreite stabil.
                    repeat(columns - rowCards.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}
@Composable
fun HomeMenuCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, scaleDown = 0.96f)
    Card(
        onClick = {
            triggerHaptic(view, HapticType.CLICK)
            onClick()
        },
        modifier = modifier
            .fillMaxWidth()
            .focusRing(MaterialTheme.shapes.extraLarge)
            .scaleOnPress(scale),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        interactionSource = interaction
    ) {
        Row(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.8f)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CookieShape(scallops = 8, amplitude = 0.08f))
                    .background(contentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

// ====================================================================================
// SUB-SCREEN 2: URL SCAN SCREEN
// ====================================================================================
@Composable
fun UrlScanScreen(
    apiKeySaved: Boolean,
    onScan: (String) -> Unit
) {
    val view = LocalView.current
    var urlText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            stringResource(R.string.url_heading),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black
        )
        Text(
            stringResource(R.string.url_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val urlEntry = rememberTextEntryState()
        OutlinedTextField(
            value = urlText,
            readOnly = urlEntry.readOnly,
            supportingText = urlEntry.confirmHint(),
            onValueChange = { urlText = it },
            label = { Text(stringResource(R.string.url_label)) },
            placeholder = { Text("https://example.com/suspicious-file") },
            modifier = Modifier.fillMaxWidth().textEntry(urlEntry).dpadEscape(),
            shape = MaterialTheme.shapes.large,
            singleLine = true,
            trailingIcon = {
                if (urlText.isNotEmpty()) {
                    IconButton(onClick = { urlText = "" }) {
                        Icon(Icons.Default.Clear, stringResource(R.string.common_clear))
                    }
                }
            }
        )

        // Einfügen nur auf ausdrücklichen Tipp: Veto liest die Zwischenablage nie von selbst.
        // Die Adresse landet im Feld und wird erst mit "Link analysieren" gesendet.
        val context = LocalContext.current
        var pasteFailed by remember { mutableStateOf(false) }
        OutlinedButton(
            onClick = {
                triggerHaptic(view, HapticType.CLICK)
                val pasted = readClipboardText(context)
                pasteFailed = pasted.isNullOrBlank()
                if (!pasteFailed) urlText = pasted!!.trim()
            },
            modifier = Modifier.fillMaxWidth().focusRing()
        ) {
            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.url_paste), modifier = Modifier.padding(start = 8.dp))
        }
        if (pasteFailed) {
            Text(
                stringResource(R.string.url_paste_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.weight(1f))

        GradientButton(
            text = stringResource(R.string.url_analyze),
            icon = Icons.AutoMirrored.Filled.Send,
            enabled = urlText.isNotBlank() && apiKeySaved,
            onClick = { onScan(urlText) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ====================================================================================
// SUB-SCREEN 3: CUSTOM FILE SCAN SCREEN
// ====================================================================================
@Composable
fun CustomFileScanScreen(
    apiKeySaved: Boolean,
    onFileSelected: (Uri) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf("") }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            triggerHaptic(view, HapticType.CLICK)
            selectedFileUri = uri
            selectedFileName = getFileName(context, uri) ?: context.getString(R.string.file_selected_fallback)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            stringResource(R.string.file_heading),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black
        )
        Text(
            stringResource(R.string.file_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Satisfying Drag & Drop Styled Select Card
        val pickerInteraction = remember { MutableInteractionSource() }
        val pickerScale = pressScale(pickerInteraction, scaleDown = 0.98f)
        Card(
            onClick = {
                triggerHaptic(view, HapticType.CLICK)
                try {
                    filePickerLauncher.launch("*/*")
                } catch (_: ActivityNotFoundException) {
                    // Viele Fernseher haben keine Dateiauswahl.
                    Toast.makeText(context, R.string.file_picker_unavailable, Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .focusRing(MaterialTheme.shapes.extraLarge)
                .scaleOnPress(pickerScale),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = if (selectedFileUri != null) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                }
            ),
            interactionSource = pickerInteraction
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .background(
                                if (selectedFileUri != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (selectedFileUri != null) Icons.Default.Done else Icons.Default.Refresh,
                            contentDescription = null,
                            tint = if (selectedFileUri != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    if (selectedFileUri != null) {
                        Text(
                            stringResource(R.string.file_selected_label),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            selectedFileName,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            stringResource(R.string.file_choose_other),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            stringResource(R.string.file_choose),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            stringResource(R.string.file_all_formats),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        GradientButton(
            text = stringResource(R.string.file_start),
            icon = Icons.Default.Shield,
            enabled = selectedFileUri != null && apiKeySaved,
            onClick = { selectedFileUri?.let { onFileSelected(it) } },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun getFileName(context: Context, uri: Uri): String? {
    var result: String? = null
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (columnIndex != -1) {
                    result = cursor.getString(columnIndex)
                }
            }
        }
    }
    if (result == null) {
        result = uri.path
        val cut = result?.lastIndexOf('/')
        if (cut != null && cut != -1) {
            result = result?.substring(cut + 1)
        }
    }
    return result
}

// ====================================================================================
// SUB-SCREEN 4: INSTALLED APPS SCAN SCREEN
// ====================================================================================
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun InstalledAppsScreen(
    appList: AppListState,
    apiKeySaved: Boolean,
    /** Vollständige Prüfung: großer Fortschritt, Benachrichtigung, Bericht am Ende. */
    onAppSelected: (InstalledApp) -> Unit,
    loadIcon: suspend (String) -> ImageBitmap? = { null },
    records: Map<String, AppScanRecord> = emptyMap(),
    bulkCheck: BulkCheckState = BulkCheckState.Idle,
    requestsUsedToday: Int = 0,
    showSystemApps: Boolean = false,
    onSetShowSystemApps: (Boolean) -> Unit = {},
    /** Öffnet den Warndialog für einen (weiteren) Sammellauf. */
    onRequestBulkRun: () -> Unit = {},
    onCancelBulkCheck: () -> Unit = {},
    onAcknowledgeBulkCheck: () -> Unit = {},
    onRefreshApps: () -> Unit = {},
    /** Wie viele Apps zum Upload angeboten werden dürfen (siehe UploadEligibilityRules). */
    uploadCandidateCount: Int = 0,
    onOpenUploadReview: () -> Unit = {},
    viewState: DashboardViewState = rememberDashboardViewState()
) {
    val view = LocalView.current
    var searchQuery by viewState.searchQueryState
    var filter by viewState.filterState
    var detailApp by remember { mutableStateOf<InstalledApp?>(null) }

    val apps = appList.appsOrEmpty
    val isLoading = appList is AppListState.Loading

    fun recordFor(app: InstalledApp): AppScanRecord? =
        records[app.packageName]?.takeIf { it.matches(app.versionCode, app.apkSize) }

    val userApps = remember(apps) { apps.filterNot { it.isSystem } }
    val checkedApps = remember(userApps, records) { userApps.filter { recordFor(it) != null } }
    val unknownCount = remember(checkedApps, records) {
        checkedApps.count { recordFor(it)?.outcome == AppScanOutcome.UNKNOWN }
    }
    val detectionCount = remember(checkedApps, records) {
        checkedApps.count { (recordFor(it)?.flagged ?: 0) > 0 }
    }
    val pendingCount = userApps.size - checkedApps.size
    val estimateMinutes = ((pendingCount * ApiBudgetRepository.MIN_INTERVAL_MS) / 60_000L).toInt()

    val visibleApps = remember(apps, searchQuery, filter, records) {
        apps
            .filter { app ->
                searchQuery.isBlank() ||
                    app.name.contains(searchQuery, ignoreCase = true) ||
                    app.packageName.contains(searchQuery, ignoreCase = true) ||
                    app.versionName?.contains(searchQuery, ignoreCase = true) == true
            }
            .filter { app ->
                when (filter) {
                    AppFilter.ALL -> true
                    AppFilter.UNCHECKED -> recordFor(app) == null
                    AppFilter.UNKNOWN -> recordFor(app)?.outcome == AppScanOutcome.UNKNOWN
                }
            }
            // Treffer nach oben: sonst verschwinden sie irgendwo im Alphabet.
            .sortedWith(
                compareByDescending<InstalledApp> { (recordFor(it)?.flagged ?: 0) > 0 }
                    .thenBy { it.isSystem }
                    .thenBy { it.name.lowercase() }
            )
    }

    val revealed = remember { mutableStateMapOf<String, Boolean>() }

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = onRefreshApps,
            modifier = Modifier.fillMaxSize()
        ) {
            // Alles scrollt mit – nur die Filter bleiben oben kleben, damit die Liste
            // möglichst viel Platz bekommt.
            LazyColumn(
                state = viewState.appListState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 108.dp)
            ) {
                item(key = "counts") {
                    Text(
                        if (isLoading) stringResource(R.string.applist_loading) else buildString {
                            append(pluralStringResource(R.plurals.applist_count_apps, userApps.size, userApps.size))
                            append(" · " + stringResource(R.string.bulk_sum_checked, checkedApps.size))
                            if (unknownCount > 0) append(" · " + stringResource(R.string.applist_count_unknown, unknownCount))
                            if (detectionCount > 0) append(" · " + stringResource(R.string.applist_count_detections, detectionCount))
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }

                item(key = "quota") {
                    Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                        QuotaChip(
                            used = requestsUsedToday,
                            pendingApps = pendingCount,
                            estimateMinutes = estimateMinutes
                        )
                    }
                }

                if (uploadCandidateCount > 0) {
                    item(key = "uploadEntry") {
                        Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                            OutlinedButton(
                                onClick = {
                                    triggerHaptic(view, HapticType.CLICK)
                                    onOpenUploadReview()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(pluralStringResource(R.plurals.dash_review_unknown, uploadCandidateCount, uploadCandidateCount))
                            }
                        }
                    }
                }
                item(key = "search") {
                    val searchEntry = rememberTextEntryState()
                    OutlinedTextField(
                        value = searchQuery,
                        readOnly = searchEntry.readOnly,
                        supportingText = searchEntry.confirmHint(),
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.applist_search)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .textEntry(searchEntry)
                            .dpadEscape()
                            .onFocusChanged { if (it.isFocused) triggerHaptic(view, HapticType.CLICK) },
                        shape = MaterialTheme.shapes.large,
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, null)
                                }
                            }
                        }
                    )
                }

                stickyHeader(key = "filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppFilter.entries.forEach { option ->
                            FilterChip(
                                selected = filter == option,
                                onClick = {
                                    triggerHaptic(view, HapticType.CLICK)
                                    filter = option
                                },
                                label = { Text(stringResource(option.label)) },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }

                item(key = "system-toggle") {
                    Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                        SystemAppsToggle(
                            checked = showSystemApps,
                            onCheckedChange = {
                                triggerHaptic(view, HapticType.CLICK)
                                onSetShowSystemApps(it)
                            }
                        )
                    }
                }

                if (isLoading) {
                    items(5, key = { "skeleton-$it" }) {
                        Box(modifier = Modifier.padding(horizontal = 24.dp)) { AppRowSkeleton() }
                    }
                } else if (visibleApps.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                when {
                                    apps.isEmpty() -> stringResource(R.string.applist_empty)
                                    filter == AppFilter.UNCHECKED -> stringResource(R.string.applist_all_checked)
                                    filter == AppFilter.UNKNOWN -> stringResource(R.string.applist_none_unknown)
                                    else -> stringResource(R.string.applist_no_match)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(visibleApps, key = { it.packageName }) { app ->
                        Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                            StaggeredReveal(
                                alreadyRevealed = revealed[app.packageName] == true,
                                onRevealed = { revealed[app.packageName] = true }
                            ) {
                                AppScanRow(
                                    app = app,
                                    record = recordFor(app),
                                    loadIcon = loadIcon,
                                    onOpen = {
                                        triggerHaptic(view, HapticType.CLICK)
                                        detailApp = app
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fortschritt und Abschluss bleiben unten: das ist Rückmeldung, kein Knopf.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp)
                .padding(bottom = 20.dp)
        ) {
            when (bulkCheck) {
                is BulkCheckState.Running -> BulkRunningPill(
                    state = bulkCheck,
                    onCancel = {
                        triggerHaptic(view, HapticType.CLICK)
                        onCancelBulkCheck()
                    }
                )

                is BulkCheckState.Finished -> BulkFinishedBanner(
                    state = bulkCheck,
                    onContinue = if (bulkCheck.remainingApps > 0 && apiKeySaved) {
                        {
                            triggerHaptic(view, HapticType.CLICK)
                            onAcknowledgeBulkCheck()
                            onRequestBulkRun()
                        }
                    } else null,
                    onDismiss = {
                        triggerHaptic(view, HapticType.CLICK)
                        onAcknowledgeBulkCheck()
                    }
                )

                BulkCheckState.Idle -> Unit
            }
        }
    }

    detailApp?.let { app ->
        AppDetailSheet(
            app = app,
            record = recordFor(app),
            apiKeySaved = apiKeySaved,
            onScan = {
                detailApp = null
                onAppSelected(app)
            },
            onDismiss = { detailApp = null }
        )
    }
}

/**
 * Auslöser für den Sammellauf, in der Titelleiste. Eingeklappt ein Icon; der erste Tipp
 * klappt die Beschriftung aus und sagt damit, was der zweite Tipp tun wird.
 */
@Composable
private fun BulkRunAction(
    expanded: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .padding(end = 8.dp)
            .clip(RoundedCornerShape(50))
            .background(
                if (expanded) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = if (expanded) 14.dp else 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            Icons.Default.TravelExplore,
            contentDescription = stringResource(R.string.bulk_action),
            tint = if (expanded) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp)
        )
        AnimatedVisibility(visible = expanded) {
            Text(
                stringResource(R.string.bulk_action),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1
            )
        }
    }
}

/** Filter über der Liste. Bewusst nur Zustände, keine Bewertung. */
enum class AppFilter(@androidx.annotation.StringRes val label: Int) {
    ALL(R.string.filter_all),
    UNCHECKED(R.string.filter_unchecked),
    UNKNOWN(R.string.filter_unknown)
}

/** Zeigt, was vom Tageskontingent übrig ist – und was ein voller Lauf davon kosten würde. */
@Composable
private fun QuotaChip(used: Int, pendingApps: Int, estimateMinutes: Int) {
    val remaining = ApiBudgetRepository.remaining(used)
    val low = remaining < LOW_BUDGET
    Surface(
        shape = RoundedCornerShape(50),
        color = if (low) MaterialTheme.expressive.warningContainer.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (low) MaterialTheme.expressive.warning.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.HourglassTop,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (low) MaterialTheme.expressive.warning
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                buildString {
                    append(stringResource(R.string.dash_requests_today, used, ApiBudgetRepository.DAILY_LIMIT))
                    if (pendingApps > 0) {
                        append(" · ")
                        append(pluralStringResource(R.plurals.quota_apps_left, pendingApps, pendingApps))
                        if (estimateMinutes >= 1) {
                            append(", ")
                            append(stringResource(R.string.quota_about_min, estimateMinutes))
                        }
                    }
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * System-Apps sind nur zum Ansehen: der Sammellauf überspringt sie immer, und ihre APKs
 * werden nie hochgeladen.
 */
@Composable
private fun SystemAppsToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.applist_show_system),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    stringResource(R.string.applist_show_system_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

/** Darstellung eines Prüfergebnisses in der Liste. */
private data class AppStatus(
    val label: String,
    val container: Color,
    val content: Color,
    val icon: ImageVector,
    /** Wie stark die Karte eingefärbt wird – nur Auffälliges soll herausstechen. */
    val tint: Float
)

@Composable
private fun statusFor(record: AppScanRecord?, isSystem: Boolean): AppStatus {
    val e = MaterialTheme.expressive
    val neutral = MaterialTheme.colorScheme.surfaceContainerHighest
    val onNeutral = MaterialTheme.colorScheme.onSurfaceVariant
    return when {
        record == null && isSystem ->
            AppStatus(stringResource(R.string.status_system), neutral, onNeutral, Icons.Default.Shield, 0f)

        record == null ->
            AppStatus(stringResource(R.string.status_not_checked), neutral, onNeutral, Icons.Default.Shield, 0f)

        record.outcome == AppScanOutcome.UNKNOWN -> AppStatus(
            stringResource(R.string.status_not_on_vt),
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Default.Info,
            0.3f
        )

        record.malicious > 0 -> AppStatus(
            stringResource(R.string.dash_n_malicious, record.malicious, record.total),
            e.dangerContainer, e.onDangerContainer, Icons.Default.GppBad, 0.85f
        )

        record.suspicious > 0 -> AppStatus(
            stringResource(R.string.dash_n_suspicious, record.suspicious, record.total),
            e.warningContainer, e.onWarningContainer, Icons.Default.GppMaybe, 0.7f
        )

        // Bekannt, aber (noch) ohne Engine-Ergebnisse.
        record.total == 0 ->
            AppStatus(stringResource(R.string.status_no_verdict), neutral, onNeutral, Icons.Default.Shield, 0f)

        else -> AppStatus(
            stringResource(R.string.dash_no_detections),
            e.safeContainer, e.onSafeContainer, Icons.Default.GppGood, 0.22f
        )
    }
}

/** Platzhalter, solange die App-Liste aufgebaut wird. */
@Composable
private fun AppRowSkeleton() {
    val shade = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(shade, CircleShape)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(14.dp)
                        .background(shade, RoundedCornerShape(50))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.3f)
                        .height(10.dp)
                        .background(shade, RoundedCornerShape(50))
                )
            }
        }
    }
}

@Composable
private fun AppScanRow(
    app: InstalledApp,
    record: AppScanRecord?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onOpen: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    val status = statusFor(record, app.isSystem)

    val container = if (status.tint > 0f) {
        status.container.copy(alpha = status.tint)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val outline = if (status.tint > 0.5f) status.container else MaterialTheme.colorScheme.outlineVariant

    // Icon erst laden, wenn die Zeile wirklich gebaut wird.
    var icon by remember(app.packageName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(app.packageName) { icon = loadIcon(app.packageName) }

    OutlinedCard(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .focusRing(MaterialTheme.shapes.large)
            .scaleOnPress(scale),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = container),
        border = BorderStroke(1.dp, outline),
        interactionSource = interaction
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BadgedBox(
                badge = {
                    if ((record?.flagged ?: 0) > 0) {
                        Badge(
                            containerColor = MaterialTheme.expressive.danger,
                            contentColor = Color.White
                        ) { Text("${record?.flagged}") }
                    }
                }
            ) {
                val bitmap = icon
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp)
                    )
                } else {
                    Icon(
                        Icons.Default.Android,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    app.name,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Pill(
                    text = status.label,
                    container = status.container,
                    content = status.content,
                    icon = status.icon
                )
                Text(
                    buildString {
                        append(app.packageName)
                        app.versionName?.let { append(" · $it") }
                        record?.let { append(" · " + stringResource(R.string.dash_checked_ago, relativeTime(it.checkedAt))) }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                Icons.Default.Info,
                contentDescription = stringResource(R.string.applist_details),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** "vor 5 Minuten" ohne Bibliothek – grob reicht hier völlig. */
@Composable
private fun relativeTime(epochMillis: Long): String {
    val minutes = ((System.currentTimeMillis() - epochMillis) / 60_000L).coerceAtLeast(0)
    return when {
        minutes < 1 -> stringResource(R.string.time_just_now)
        minutes < 60 -> stringResource(R.string.time_min_ago, minutes)
        minutes < 60 * 24 -> stringResource(R.string.time_h_ago, minutes / 60)
        else -> stringResource(R.string.time_d_ago, minutes / (60 * 24))
    }
}

/**
 * Letzte Rückfrage vor einem Sammellauf: was es kostet, wie lange es dauert – und der
 * wichtigste Satz, nämlich dass nichts hochgeladen wird.
 */
@Composable
private fun BulkRunWarningDialog(
    pendingApps: Int,
    estimateMinutes: Int,
    remainingRequests: Int,
    apiKeySaved: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val planned = minOf(pendingApps, ApiBudgetRepository.MAX_PER_RUN, remainingRequests)
    val view = LocalView.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.TravelExplore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(stringResource(R.string.bulk_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.bulk_dialog_body),
                    style = MaterialTheme.typography.bodyMedium
                )
                when {
                    !apiKeySaved -> Text(
                        stringResource(R.string.bulk_dialog_no_key),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )

                    planned <= 0 -> Text(
                        stringResource(R.string.bulk_dialog_nothing),
                        style = MaterialTheme.typography.bodyMedium
                    )

                    else -> {
                        Text(
                            buildString {
                                append(
                                    pluralStringResource(
                                        R.plurals.bulk_run_plan,
                                        planned,
                                        planned,
                                        ApiBudgetRepository.DAILY_LIMIT
                                    )
                                )
                                append(" ")
                                append(
                                    stringResource(
                                        R.string.bulk_run_rate,
                                        ApiBudgetRepository.PER_MINUTE_LIMIT,
                                        when {
                                            estimateMinutes < 1 -> stringResource(R.string.bulk_run_under_minute)
                                            estimateMinutes == 1 -> stringResource(R.string.bulk_run_one_minute)
                                            else -> stringResource(R.string.bulk_run_minutes, estimateMinutes)
                                        }
                                    )
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            stringResource(R.string.bulk_dialog_background),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (remainingRequests < LOW_BUDGET) {
                            Text(
                                pluralStringResource(R.plurals.dash_run_requests_left, remainingRequests, remainingRequests),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.expressive.warning
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = apiKeySaved && planned > 0,
                onClick = {
                    triggerHaptic(view, HapticType.CLICK)
                    onConfirm()
                }
            ) { Text(stringResource(R.string.common_start)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
        shape = MaterialTheme.shapes.extraLarge
    )
}

/**
 * Was Veto über eine App weiß – und ein Knopf, der den gewohnten Einzelscan startet:
 * Fortschrittsanzeige, Benachrichtigung, am Ende der vollständige Bericht. Ist die APK
 * VirusTotal unbekannt, fragt dieser Ablauf von sich aus nach dem Upload.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppDetailSheet(
    app: InstalledApp,
    record: AppScanRecord?,
    apiKeySaved: Boolean,
    onScan: () -> Unit,
    onDismiss: () -> Unit
) {
    val status = statusFor(record, app.isSystem)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                app.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black
            )
            Pill(
                text = status.label,
                container = status.container,
                content = status.content,
                icon = status.icon
            )

            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DetailRow(stringResource(R.string.detail_package), app.packageName)
                    app.versionName?.let { DetailRow(stringResource(R.string.detail_version), it) }
                    DetailRow(stringResource(R.string.detail_apk_size), formatFileSize(app.apkSize))
                    record?.let {
                        DetailRow("SHA-256", it.sha256)
                        DetailRow(stringResource(R.string.detail_checked), relativeTime(it.checkedAt))
                        if (it.outcome == AppScanOutcome.KNOWN && it.total > 0) {
                            DetailRow(stringResource(R.string.dash_detail_engines), stringResource(R.string.dash_engines_reported, it.flagged, it.total))
                        }
                    }
                    if (app.isSystem) {
                        DetailRow(stringResource(R.string.detail_type), stringResource(R.string.detail_system_never))
                    }
                }
            }

            GradientButton(
                text = when {
                    record?.outcome == AppScanOutcome.UNKNOWN -> stringResource(R.string.detail_analyze_app)
                    record == null -> stringResource(R.string.detail_scan_app)
                    else -> stringResource(R.string.detail_open_report)
                },
                icon = Icons.Default.PlayArrow,
                enabled = apiKeySaved,
                onClick = onScan,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                when {
                    app.isSystem && record?.outcome == AppScanOutcome.UNKNOWN ->
                        stringResource(R.string.detail_system_body)

                    record?.outcome == AppScanOutcome.UNKNOWN ->
                        stringResource(R.string.detail_unknown_body)

                    else ->
                        stringResource(R.string.detail_lookup_body)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SelectionContainer {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = if (label == "SHA-256") FontFamily.Monospace else null
            )
        }
    }
}

@Composable
private fun BulkRunningPill(
    state: BulkCheckState.Running,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Row(
                modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        BulkCheckText.progress(LocalContext.current.asTextSource(), state),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        state.currentApp,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onCancel) {
                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.bulk_stop_checking))
                }
            }
            LinearProgressIndicator(
                progress = {
                    state.fraction
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun BulkFinishedBanner(
    state: BulkCheckState.Finished,
    onContinue: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val headline = when (state.reason) {
        StopReason.COMPLETED -> stringResource(R.string.bulk_all_checked)
        StopReason.RUN_LIMIT -> pluralStringResource(R.plurals.bulk_paused_after, state.checked, state.checked)
        StopReason.DAILY_LIMIT -> stringResource(R.string.bulk_daily_limit)
        StopReason.RATE_LIMITED -> stringResource(R.string.bulk_rate_limited)
        StopReason.NO_API_KEY -> stringResource(R.string.bulk_no_key)
        StopReason.CANCELLED -> stringResource(R.string.bulk_stopped)
        StopReason.ERROR -> stringResource(R.string.bulk_stopped_unexpectedly)
        StopReason.BUSY -> stringResource(R.string.bulk_busy)
    }
    val detail = when (state.reason) {
        StopReason.NO_API_KEY -> stringResource(R.string.bulk_no_key_detail)
        StopReason.BUSY -> stringResource(R.string.bulk_busy_detail)
        StopReason.DAILY_LIMIT ->
            pluralStringResource(R.plurals.bulk_daily_limit_detail, state.remainingApps, ApiBudgetRepository.DAILY_LIMIT, state.remainingApps)

        StopReason.RATE_LIMITED ->
            pluralStringResource(R.plurals.bulk_rate_limited_detail, state.remainingApps, state.remainingApps)

        else -> buildString {
            append(stringResource(R.string.bulk_sum_checked, state.checked))
            if (state.unknown > 0) append(stringResource(R.string.bulk_sum_unknown, state.unknown))
            if (state.flagged > 0) append(stringResource(R.string.bulk_sum_flagged, state.flagged))
            if (state.failed > 0) append(pluralStringResource(R.plurals.bulk_sum_failed, state.failed, state.failed))
            if (state.remainingApps > 0) append(stringResource(R.string.bulk_sum_left, state.remainingApps))
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        headline,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_got_it)) }
            }
            if (onContinue != null) {
                GradientButton(
                    text = stringResource(R.string.bulk_continue_rest),
                    icon = Icons.Default.PlayArrow,
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** Ab wann die Kontingent-Anzeige warnt. */
private const val LOW_BUDGET = 50


// ====================================================================================
// SUB-SCREEN: SAVED SCANS
// ====================================================================================
@Composable
fun SavedScansScreen(
    savedScans: List<SavedScan>,
    apiKeySaved: Boolean,
    onOpenSavedScan: (SavedScan) -> Unit,
    onDeleteSavedScan: (SavedScan) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.saved_heading),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black
        )
        Text(
            text = if (apiKeySaved) {
                stringResource(R.string.saved_refresh_note)
            } else {
                stringResource(R.string.saved_no_key_note)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (savedScans.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CookieShape(scallops = 10, amplitude = 0.07f))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Bookmarks,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Text(stringResource(R.string.saved_empty_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(R.string.saved_empty_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(savedScans, key = { it.id }) { saved ->
                    SavedScanCard(
                        saved = saved,
                        onOpen = { onOpenSavedScan(saved) },
                        onDelete = { onDeleteSavedScan(saved) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedScanCard(
    saved: SavedScan,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val view = LocalView.current
    val e = MaterialTheme.expressive
    val stats = saved.report.data.attributes.lastAnalysisStats
    val flagged = stats.malicious + stats.suspicious

    val (accent, icon) = when {
        stats.malicious > 0 -> e.danger to Icons.Default.GppBad
        stats.suspicious > 0 -> e.warning to Icons.Default.GppMaybe
        stats.total > 0 -> e.safe to Icons.Default.GppGood
        else -> MaterialTheme.colorScheme.outline to Icons.Default.Shield
    }
    val verdictText = if (flagged > 0) stringResource(R.string.saved_detections, flagged, stats.total) else stringResource(R.string.dash_no_detections)

    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    Card(
        onClick = {
            triggerHaptic(view, HapticType.CLICK)
            onOpen()
        },
        modifier = Modifier
            .fillMaxWidth()
            .scaleOnPress(scale),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        interactionSource = interaction
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CookieShape(scallops = 8, amplitude = 0.08f))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    saved.label,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$verdictText · ${formatEpochSeconds(saved.savedAt / 1000)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (flagged > 0) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = {
                triggerHaptic(view, HapticType.CLICK)
                onDelete()
            }) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.saved_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ====================================================================================
// SUB-SCREEN 5: SETTINGS SCREEN (Schnittstelle API-Key)
// ====================================================================================
@Composable
fun SettingsScreen(
    apiKeySaved: Boolean,
    onSaveApiKey: (String) -> Unit,
    showHelp: Boolean,
    onSetShowHelp: (Boolean) -> Unit,
    askBeforeUpload: Boolean = true,
    onSetAskBeforeUpload: (Boolean) -> Unit = {},
    hideWebApks: Boolean = true,
    onSetHideWebApks: (Boolean) -> Unit = {},
    webApkCount: Int = 0
) {
    val view = LocalView.current
    val context = LocalContext.current
    var keyInput by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            stringResource(R.string.settings_configuration),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black
        )

        // API Key Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = if (apiKeySaved) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                }
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    if (apiKeySaved) Icons.Default.Done else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (apiKeySaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
                Column {
                    Text(
                        if (apiKeySaved) stringResource(R.string.settings_key_ok) else stringResource(R.string.settings_key_missing),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        if (apiKeySaved) stringResource(R.string.settings_key_ok_body) else stringResource(R.string.settings_key_missing_body),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        val keyEntry = rememberTextEntryState()
        OutlinedTextField(
            value = keyInput,
            readOnly = keyEntry.readOnly,
            supportingText = keyEntry.confirmHint(),
            onValueChange = { keyInput = it },
            label = { Text(stringResource(R.string.settings_key_label)) },
            placeholder = { Text(stringResource(R.string.settings_key_placeholder)) },
            modifier = Modifier.fillMaxWidth().textEntry(keyEntry).dpadEscape(),
            shape = MaterialTheme.shapes.large,
            singleLine = true,
            visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            // Verhindert, dass die Tastatur den Key lernt oder als Vorschlag anbietet.
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false
            ),
            trailingIcon = {
                IconButton(onClick = { keyVisible = !keyVisible }) {
                    Icon(
                        if (keyVisible) Icons.Default.Lock else Icons.Default.Settings,
                        contentDescription = if (keyVisible) stringResource(R.string.settings_hide) else stringResource(R.string.settings_show)
                    )
                }
            }
        )

        GradientButton(
            text = stringResource(R.string.settings_save_key),
            icon = Icons.Default.Done,
            enabled = keyInput.isNotBlank(),
            onClick = {
                if (keyInput.isNotBlank()) {
                    onSaveApiKey(keyInput.trim())
                    keyInput = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Report display preferences
        Text(
            stringResource(R.string.settings_report_display),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_help_icons), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.settings_help_icons_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showHelp,
                    onCheckedChange = {
                        triggerHaptic(view, HapticType.CLICK)
                        onSetShowHelp(it)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Upload-Verhalten: die Rückfrage vor jedem Upload lässt sich abschalten.
        Text(
            stringResource(R.string.settings_uploads),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_ask_upload), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        if (askBeforeUpload) {
                            stringResource(R.string.settings_ask_on)
                        } else {
                            stringResource(R.string.settings_ask_off)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (askBeforeUpload) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.error
                    )
                }
                Switch(
                    checked = askBeforeUpload,
                    onCheckedChange = {
                        triggerHaptic(view, HapticType.CLICK)
                        onSetAskBeforeUpload(it)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // App-Liste aufräumen: Chromes Webseiten-Verknüpfungen sind keine echten Apps.
        Text(
            stringResource(R.string.settings_app_list),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.settings_hide_webapks),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        buildString {
                            append(stringResource(R.string.webapk_explain))
                            if (webApkCount > 0) {
                                append(" ")
                                append(
                                    stringResource(
                                        if (hideWebApks) R.string.webapk_hiding else R.string.webapk_showing,
                                        webApkCount
                                    )
                                )
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = hideWebApks,
                    onCheckedChange = {
                        triggerHaptic(view, HapticType.CLICK)
                        onSetHideWebApks(it)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // FAQ / Instructions
        Text(
            stringResource(R.string.settings_key_how),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    stringResource(R.string.settings_key_how_body),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    stringResource(R.string.settings_key_limit_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = {
                        triggerHaptic(view, HapticType.CLICK)
                        openUrl(context, VT_API_KEY_URL)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.common_get_api_key), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Liest den Text der Zwischenablage. Nur aus einem Klick-Handler aufrufen: Android 12+ zeigt dabei
 * einen Hinweis, und Veto liest die Zwischenablage sonst nie.
 */
internal fun readClipboardText(context: Context): String? {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
    val clip = clipboard?.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
}
