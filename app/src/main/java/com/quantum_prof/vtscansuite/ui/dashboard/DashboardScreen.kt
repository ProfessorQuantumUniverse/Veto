// ui/dashboard/DashboardScreen.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import android.animation.ValueAnimator
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.data.model.SavedScan
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.security.BuildIntegrity
import com.quantum_prof.vtscansuite.ui.components.BarTitle
import com.quantum_prof.vtscansuite.ui.components.votering.Ballot
import com.quantum_prof.vtscansuite.ui.components.votering.OPEN_SEATS
import com.quantum_prof.vtscansuite.ui.components.votering.RingTimeline
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.VoteRing
import com.quantum_prof.vtscansuite.ui.theme.Motion
import com.quantum_prof.vtscansuite.ui.theme.fadeThrough
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
import com.quantum_prof.vtscansuite.ui.wording.Wording
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class DashboardSubScreen {
    Home,
    UrlScan,
    CustomFileScan,
    InstalledApps,
    SavedScans,
    Settings
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun DashboardScreen(
    state: DashboardState,
    appList: AppListState,
    clipboardUrl: String?,
    apiKeySaved: Boolean,
    savedScans: List<SavedScan>,
    onAppSelected: (InstalledApp) -> Unit,
    onManualScan: (String) -> Unit,
    onCustomFileSelected: (Uri) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onOpenSavedScan: (SavedScan) -> Unit,
    onDeleteSavedScan: (SavedScan) -> Unit,
    onRestoreSavedScan: (SavedScan) -> Unit = {},
    onNavigateToResults: (DashboardState.Success) -> Unit,
    onDismissError: () -> Unit,
    showHelp: Boolean,
    onSetShowHelp: (Boolean) -> Unit,
    /** Gibt den Upload genau dieser einen Datei frei. */
    onConfirmUpload: () -> Unit = {},
    /** Bricht den Scan ab, ohne die Datei hochzuladen. */
    onDeclineUpload: () -> Unit = {},
    onCancelScan: () -> Unit = {},
    onRetryScan: () -> Unit = {},
    /** Ob vor jedem Upload zurückgefragt wird (Einstellung). */
    askBeforeUpload: Boolean = true,
    onSetAskBeforeUpload: (Boolean) -> Unit = {},
    showCommunity: Boolean = true,
    onSetShowCommunity: (Boolean) -> Unit = {},
    wallpaperColors: Boolean = false,
    onSetWallpaperColors: (Boolean) -> Unit = {},
    onSetWording: (Wording) -> Unit = {},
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
    /** Tageslimit des Schlüssels, laut letztem Abgleich mit VirusTotal. */
    dailyLimit: Int = ApiBudgetRepository.DAILY_LIMIT,
    /** Nicht null, wenn diese Installation nicht vom Entwickler signiert ist. */
    unofficialBuild: BuildIntegrity.Result? = null,
    onDismissUnofficialBuild: () -> Unit = {},
    /** Einmaliger Hinweis nach dem Update: Indigo statt Hintergrundbild-Farben. */
    showColorNotice: Boolean = false,
    onDismissColorNotice: () -> Unit = {},
    /** Unterseite, die von außen verlangt wurde, etwa vom Widget. */
    opening: DashboardSubScreen? = null,
    onOpened: () -> Unit = {}
) {
    val view = LocalView.current
    // rememberSaveable: Zusammen mit dem SaveableStateHolder in MainActivity bleibt die
    // Unterseite erhalten, während ein Bericht offen ist (Issue #7).
    var currentScreen by rememberSaveable { mutableStateOf(DashboardSubScreen.Home) }

    // Systemzurück auf einem Unterbildschirm -> zurück zur Startseite (App nicht schließen).
    // Unterseiten sind nur von der Startseite aus erreichbar, die Startseite ist also immer
    // der vorherige Bildschirm. Aus einem Bericht kommt man über MainActivity zurück auf die
    // Unterseite, von der aus er geöffnet wurde.
    BackHandler(enabled = currentScreen != DashboardSubScreen.Home) {
        triggerHaptic(view, HapticType.CLICK)
        currentScreen = DashboardSubScreen.Home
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
    // Gemerkt wird, welcher: Ein neuer Scan zeigt sich wieder, eine Drehung ändert nichts.
    val runningSince = (state as? DashboardState.Loading)?.startedAt
    var hiddenScan by rememberSaveable { mutableStateOf<Long?>(null) }
    val backgrounded = runningSince != null && runningSince == hiddenScan

    // Das Fenster bleibt über ein frisches Ergebnis hinaus stehen: Von dort wandert der Ring ins Urteil.
    var windowOpen by remember { mutableStateOf(false) }
    windowOpen = when (state) {
        is DashboardState.Loading -> !backgrounded
        is DashboardState.Success -> windowOpen
        else -> state.isConsulting
    }

    // Zurück, während das Scan-Fenster offen ist. Steht nach dem oberen Handler und hat deshalb
    // Vorrang: Sonst spränge die Unterseite darunter unbemerkt auf die Startseite.
    BackHandler(enabled = windowOpen && state.isConsulting) {
        triggerHaptic(view, HapticType.CLICK)
        when (state) {
            is DashboardState.Loading -> hiddenScan = runningSince
            is DashboardState.UploadConsent -> onDeclineUpload()
            else -> onDismissError()
        }
    }

    // Navigationstrigger bei erfolgreichem Scan-Durchlauf
    LaunchedEffect(state) {
        if (state is DashboardState.Success) {
            onNavigateToResults(state)
        }
    }

    val snackbars = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedText = stringResource(R.string.saved_deleted)
    val undoText = stringResource(R.string.saved_undo)
    fun delete(saved: SavedScan) {
        onDeleteSavedScan(saved)
        scope.launch {
            // Nur das zuletzt Gelöschte kommt zurück, also steht auch nur dafür ein Hinweis da.
            snackbars.currentSnackbarData?.dismiss()
            val result = snackbars.showSnackbar(deletedText, undoText, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) {
                triggerHaptic(view, HapticType.CLICK)
                onRestoreSavedScan(saved)
            }
        }
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    val appRing = remember(appList, appRecords) {
        (appList as? AppListState.Ready)?.let { appRingOf(it.apps, appRecords) }
    }
    // Baut sich beim ersten Anzeigen einmal auf, danach steht der Ring sofort da.
    var ringAssembled by rememberSaveable { mutableStateOf(false) }
    val ringTime = remember {
        Animatable(
            if (ringAssembled || !ValueAnimator.areAnimatorsEnabled()) RingTimeline.END else RingTimeline.QUIET
        )
    }
    LaunchedEffect(appRing != null) {
        if (appRing != null && !ringAssembled) {
            ringAssembled = true
            ringTime.animateTo(RingTimeline.END, tween(700, easing = LinearEasing))
        }
    }
    var appsFilter by rememberSaveable { mutableStateOf(AppFilter.ALL) }
    LaunchedEffect(opening) {
        if (opening != null) {
            appsFilter = AppFilter.ALL
            currentScreen = opening
            onOpened()
        }
    }

    // Das echte Tageslimit für alle Anzeigen darunter (Startseite, App Scanner, Dialoge).
    CompositionLocalProvider(LocalDailyLimit provides dailyLimit) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                // Was unter dem Scan-Fenster liegt, soll auch TalkBack nicht erreichen.
                .then(if (windowOpen) Modifier.clearAndSetSemantics {} else Modifier),
            snackbarHost = { SnackbarHost(snackbars) },
            topBar = {
                CenterAlignedTopAppBar(
                    scrollBehavior = scrollBehavior,
                    title = {
                        BarTitle(
                            when (currentScreen) {
                                DashboardSubScreen.Home -> "Veto"
                                DashboardSubScreen.UrlScan -> "Link Scanner"
                                DashboardSubScreen.CustomFileScan -> "File Scanner"
                                DashboardSubScreen.InstalledApps -> "App Scanner"
                                DashboardSubScreen.SavedScans -> "Saved Scans"
                                DashboardSubScreen.Settings -> "Settings"
                            }
                        )
                    },
                    navigationIcon = {
                        if (currentScreen != DashboardSubScreen.Home) {
                            IconButton(onClick = {
                                triggerHaptic(view, HapticType.CLICK)
                                currentScreen = DashboardSubScreen.Home
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    actions = {
                        if (currentScreen == DashboardSubScreen.Home) {
                            IconButton(onClick = {
                                triggerHaptic(view, HapticType.CLICK)
                                currentScreen = DashboardSubScreen.Settings
                            }) {
                                Icon(Icons.Default.Settings, contentDescription = "Settings")
                            }
                        }
                        if (currentScreen == DashboardSubScreen.InstalledApps) {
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
            SharedTransitionLayout {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = { fadeThrough() },
                label = "subScreenNav",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) { screen ->
                // Der Ring der Apps wandert zwischen Startseite und Liste mit.
                val sharedRing = Modifier.sharedElement(
                    rememberSharedContentState("app-ring"),
                    animatedVisibilityScope = this@AnimatedContent
                )
                // Navigations-Routing für Sub-Screens
                when (screen) {
                    DashboardSubScreen.Home -> HomeScreen(
                        apiKeySaved = apiKeySaved,
                        appRing = appRing,
                        bulkCheck = bulkCheck,
                        dailyLimit = dailyLimit,
                        ringTime = { ringTime.value },
                        ringModifier = sharedRing,
                        // Die Zahl steht schon am Ziel, der Ring fliegt noch: erst nach ihm zeigen.
                        ringAnswerModifier = Modifier.animateEnterExit(
                            enter = fadeIn(tween(180, delayMillis = 260)),
                            exit = fadeOut(tween(60))
                        ),
                        onOpenApps = { filter ->
                            appsFilter = filter
                            currentScreen = DashboardSubScreen.InstalledApps
                        },
                        unofficialBuild = unofficialBuild,
                        onDismissUnofficialBuild = onDismissUnofficialBuild,
                        showColorNotice = showColorNotice,
                        onUseWallpaperColors = { onSetWallpaperColors(true) },
                        onDismissColorNotice = onDismissColorNotice,
                        clipboardUrl = clipboardUrl,
                        savedCount = savedScans.size,
                        requestsUsedToday = requestsUsedToday,
                        onScanClipboard = { url ->
                            onManualScan(url)
                        },
                        onNavigateTo = { screen ->
                            currentScreen = screen
                        }
                    )
                    DashboardSubScreen.UrlScan -> UrlScanScreen(
                        apiKeySaved = apiKeySaved,
                        clipboardUrl = clipboardUrl,
                        onScan = { onManualScan(it) }
                    )
                    DashboardSubScreen.CustomFileScan -> CustomFileScanScreen(
                        apiKeySaved = apiKeySaved,
                        onFileSelected = { onCustomFileSelected(it) }
                    )
                    DashboardSubScreen.InstalledApps -> InstalledAppsScreen(
                        appList = appList,
                        ring = appRing,
                        ringModifier = sharedRing,
                        initialFilter = appsFilter,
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
                        onRefreshApps = onRefreshApps
                    )
                    DashboardSubScreen.SavedScans -> SavedScansScreen(
                        savedScans = savedScans,
                        apiKeySaved = apiKeySaved,
                        onOpenSavedScan = { onOpenSavedScan(it) },
                        onDeleteSavedScan = ::delete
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
                        showCommunity = showCommunity,
                        onSetShowCommunity = onSetShowCommunity,
                        wallpaperColors = wallpaperColors,
                        onSetWallpaperColors = onSetWallpaperColors,
                        onSetWording = onSetWording,
                        hideWebApks = hideWebApks,
                        onSetHideWebApks = onSetHideWebApks,
                        webApkCount = webApkCount
                    )
                }
            }
            }
        }

        // 1. Die Beratung: vom Nachschlagen bis kurz vor das Urteil
        AnimatedVisibility(
            visible = windowOpen,
            enter = fadeIn(tween(Motion.DurationShort)),
            exit = fadeOut(tween(Motion.DurationMedium))
        ) {
            // Beim Schließen ist der Scan schon vorbei: den letzten Stand stehen lassen.
            var shown by remember { mutableStateOf(state) }
            if (state.isConsulting) shown = state
            ScanWindow(
                state = shown,
                isOver = !state.isConsulting,
                onRunInBackground = { hiddenScan = runningSince },
                onCancel = onCancelScan,
                onRetry = onRetryScan,
                onClose = onDismissError,
                onConfirmUpload = onConfirmUpload,
                onDeclineUpload = onDeclineUpload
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
                    hiddenScan = null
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
                        stringResource(R.string.scan_in_background),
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
                remainingRequests = ApiBudgetRepository.remaining(requestsUsedToday, dailyLimit),
                apiKeySaved = apiKeySaved,
                onConfirm = {
                    showRunWarning = false
                    onCheckAllHashes()
                },
                onDismiss = { showRunWarning = false }
            )
        }
    }
    }
}

/** Hier steht nichts: ein Ring aus lauter Umrissen. */
@Composable
internal fun EmptyRing(diameter: Dp) = VoteRing(
    ballots = remember { List(OPEN_SEATS) { Ballot("", Vote.ABSTAINED) } },
    diameter = diameter,
    description = ""
)

/** Farben aus dem Hintergrundbild gibt es erst ab Android 12. */
internal val supportsWallpaperColors = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Tageslimit des API-Schlüssels; Vorgabe ist das des kostenlosen Schlüssels. */
internal val LocalDailyLimit = staticCompositionLocalOf { ApiBudgetRepository.DAILY_LIMIT }
