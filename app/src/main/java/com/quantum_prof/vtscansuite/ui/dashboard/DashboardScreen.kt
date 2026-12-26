// ui/dashboard/DashboardScreen.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import android.animation.ValueAnimator
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.vector.ImageVector
import com.quantum_prof.vtscansuite.data.model.AppScanOutcome
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.scan.StopReason
import com.quantum_prof.vtscansuite.ui.components.Pill
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.data.model.SavedScan
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.ui.components.ExpressiveProgressBar
import com.quantum_prof.vtscansuite.ui.components.GradientButton
import com.quantum_prof.vtscansuite.ui.components.StaggeredReveal
import com.quantum_prof.vtscansuite.ui.components.SupportSection
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.security.BuildIntegrity
import com.quantum_prof.vtscansuite.ui.components.BarTitle
import com.quantum_prof.vtscansuite.ui.components.votering.RingTimeline
import com.quantum_prof.vtscansuite.ui.theme.CookieShape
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
    onNavigateToResults: (DashboardState.Success) -> Unit,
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
    showCommunity: Boolean = true,
    onSetShowCommunity: (Boolean) -> Unit = {},
    wallpaperColors: Boolean = false,
    onSetWallpaperColors: (Boolean) -> Unit = {},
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
    onDismissColorNotice: () -> Unit = {}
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
    var backgrounded by remember { mutableStateOf(false) }
    // Bei jedem neuen Scan (neue Startzeit) das Overlay wieder einblenden
    LaunchedEffect((state as? DashboardState.Loading)?.startedAt) {
        if (state is DashboardState.Loading) backgrounded = false
    }

    // Zurück, während das Scan-Overlay sichtbar ist: wie "Im Hintergrund weiter".
    // Ohne diesen Handler griff der obere, und die Unterseite unter dem Overlay sprang
    // unbemerkt auf die Startseite - nach dem Bericht landete man dann dort statt z.B.
    // im App Scanner. Steht nach dem oberen Handler und hat deshalb Vorrang.
    BackHandler(enabled = state is DashboardState.Loading && !backgrounded) {
        triggerHaptic(view, HapticType.CLICK)
        backgrounded = true
    }

    // Navigationstrigger bei erfolgreichem Scan-Durchlauf
    LaunchedEffect(state) {
        if (state is DashboardState.Success) {
            onNavigateToResults(state)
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

    // Das echte Tageslimit für alle Anzeigen darunter (Startseite, App Scanner, Dialoge).
    CompositionLocalProvider(LocalDailyLimit provides dailyLimit) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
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
                        onOpenApps = { onlyVetoes ->
                            appsFilter = if (onlyVetoes) AppFilter.VETOES else AppFilter.ALL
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
                        showCommunity = showCommunity,
                        onSetShowCommunity = onSetShowCommunity,
                        wallpaperColors = wallpaperColors,
                        onSetWallpaperColors = onSetWallpaperColors,
                        hideWebApks = hideWebApks,
                        onSetHideWebApks = onSetHideWebApks,
                        webApkCount = webApkCount
                    )
                }
            }
            }
        }

        // 1. SATISFYING FULL SCREEN LOADING OVERLAY
        AnimatedVisibility(
            visible = state is DashboardState.Loading && !backgrounded,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f)
        ) {
            // Beim Ausblenden ist der Scan schon vorbei: den letzten Stand stehen lassen.
            var loading by remember { mutableStateOf<DashboardState.Loading?>(null) }
            (state as? DashboardState.Loading)?.let { loading = it }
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
                        "Scanning in background…",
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
                title = { Text("Upload to analyze?") },
                text = {
                    Text(
                        buildString {
                            append("VirusTotal has no report for ")
                            append(state.label.ifBlank { "this file" })
                            append(" ($sizeText), so analyzing it means uploading the whole file.\n\n")
                            if (state.isInstalledApp) {
                                append("This APK belongs to its developer, not to you. ")
                            }
                            append(
                                "Uploaded files are shared with VirusTotal's security partners " +
                                    "and cannot be withdrawn. Only upload what you are entitled to share."
                            )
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
                    ) { Text("Upload and scan") }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            triggerHaptic(view, HapticType.CLICK)
                            onDeclineUpload()
                        }
                    ) { Text("Don't upload") }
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
                        Text(if (isRateLimit) "OK, I'll wait" else "Got it")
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
                        if (isRateLimit) "Rate limit reached" else "Scan failed",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        state.errorMsg,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                shape = MaterialTheme.shapes.extraLarge
            )
        }
    }
    }
}

/** Farben aus dem Hintergrundbild gibt es erst ab Android 12. */
internal val supportsWallpaperColors = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Tageslimit des API-Schlüssels; Vorgabe ist das des kostenlosen Schlüssels. */
private val LocalDailyLimit = staticCompositionLocalOf { ApiBudgetRepository.DAILY_LIMIT }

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
                    text = loading?.message ?: "Working…",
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
                    text = loading?.progress?.let { "$mmss · ${(it * 100).toInt()}% uploaded" }
                        ?: "$mmss · ${estimateText(loading?.phase, elapsedSec)}",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "VirusTotal scans can take a while for new files. You can close the app — we'll send a notification when the results are ready.",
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
                    Text("Run in background", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Grobe, ehrliche Zeitschätzung je nach Phase. */
private fun estimateText(phase: ScanPhase?, elapsedSec: Long): String = when (phase) {
    ScanPhase.UPLOADING -> "uploading…"
    ScanPhase.SUBMITTING -> "submitting URL…"
    ScanPhase.ANALYZING ->
        if (elapsedSec < 120) "estimated wait: up to ~2 min"
        else "still analyzing — large or brand-new files can take several minutes"
    ScanPhase.FETCHING -> "almost done…"
    else -> "checking database…"
}

// ====================================================================================
// SUB-SCREEN 2: URL SCAN SCREEN
// ====================================================================================
@Composable
fun UrlScanScreen(
    apiKeySaved: Boolean,
    clipboardUrl: String?,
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
            "Scan suspicious web addresses",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black
        )
        Text(
            "Enter any web address. VirusTotal checks it against 90+ URL/domain blocklists and security engines, then returns a full verdict.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = urlText,
            onValueChange = { urlText = it },
            label = { Text("Enter a URL (e.g. google.com)") },
            placeholder = { Text("https://example.com/suspicious-file") },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            singleLine = true,
            trailingIcon = {
                if (urlText.isNotEmpty()) {
                    IconButton(onClick = { urlText = "" }) {
                        Icon(Icons.Default.Clear, "Clear")
                    }
                }
            }
        )

        // Clipboard Helper Card
        if (!clipboardUrl.isNullOrBlank()) {
            val clipInteraction = remember { MutableInteractionSource() }
            val clipScale = pressScale(clipInteraction)
            Card(
                onClick = {
                    triggerHaptic(view, HapticType.CLICK)
                    urlText = clipboardUrl
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .scaleOnPress(clipScale),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                interactionSource = clipInteraction
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Paste from clipboard",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            clipboardUrl,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        GradientButton(
            text = "Analyze link",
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
            selectedFileName = getFileName(context, uri) ?: "Selected file"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            "Check a local file",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black
        )
        Text(
            "Pick a document, image, PDF or APK. The file is hashed first; if a report already exists it loads instantly, otherwise it's uploaded and analyzed live.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Satisfying Drag & Drop Styled Select Card
        val pickerInteraction = remember { MutableInteractionSource() }
        val pickerScale = pressScale(pickerInteraction, scaleDown = 0.98f)
        Card(
            onClick = {
                triggerHaptic(view, HapticType.CLICK)
                filePickerLauncher.launch("*/*")
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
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
                            "Selected file:",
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
                            "Tap to choose a different file",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "Tap to select a file",
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "All file formats are supported",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        GradientButton(
            text = "Start security check",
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
@Suppress("ModifierParameter") // gilt dem Ring, nicht dem ganzen Bildschirm
fun InstalledAppsScreen(
    appList: AppListState,
    apiKeySaved: Boolean,
    /** Vollständige Prüfung: großer Fortschritt, Benachrichtigung, Bericht am Ende. */
    onAppSelected: (InstalledApp) -> Unit,
    loadIcon: suspend (String) -> ImageBitmap? = { null },
    records: Map<String, AppScanRecord> = emptyMap(),
    ring: AppRingState? = null,
    ringModifier: Modifier = Modifier,
    initialFilter: AppFilter = AppFilter.ALL,
    bulkCheck: BulkCheckState = BulkCheckState.Idle,
    requestsUsedToday: Int = 0,
    showSystemApps: Boolean = false,
    onSetShowSystemApps: (Boolean) -> Unit = {},
    /** Öffnet den Warndialog für einen (weiteren) Sammellauf. */
    onRequestBulkRun: () -> Unit = {},
    onCancelBulkCheck: () -> Unit = {},
    onAcknowledgeBulkCheck: () -> Unit = {},
    onRefreshApps: () -> Unit = {}
) {
    val view = LocalView.current
    // Suche und Filter überleben den Ausflug in einen Bericht (Issue #7). Die Scroll-
    // position merkt sich die LazyColumn selbst (rememberLazyListState ist speicherbar).
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(initialFilter) }
    var detailApp by remember { mutableStateOf<InstalledApp?>(null) }

    val apps = appList.appsOrEmpty
    val isLoading = appList is AppListState.Loading

    fun recordFor(app: InstalledApp): AppScanRecord? = records.currentFor(app)

    val pendingCount = ring?.let { it.apps - it.checked } ?: 0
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
                    AppFilter.UNKNOWN -> recordFor(app)?.hasNoVotes == true
                    AppFilter.VETOES -> (recordFor(app)?.malicious ?: 0) > 0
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
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 108.dp)
            ) {
                item(key = "counts") {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AppRing(ring, ringModifier, diameter = 72.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                ring?.summary() ?: stringResource(R.string.app_ring_reading),
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (ring != null && ring.apps > 0) {
                                Text(
                                    stringResource(R.string.app_ring_a11y, ring.checked, ring.apps),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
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

                item(key = "search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search apps…") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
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
                            .horizontalScroll(rememberScrollState())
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
                                label = { Text(option.label) },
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
                                    apps.isEmpty() -> "No apps found."
                                    filter == AppFilter.UNCHECKED -> "Every app has been checked."
                                    filter == AppFilter.UNKNOWN -> "No app is unknown to VirusTotal."
                                    filter == AppFilter.VETOES -> "No app has a veto."
                                    else -> "Nothing matches that search."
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
            contentDescription = "Check all app hashes",
            tint = if (expanded) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp)
        )
        AnimatedVisibility(visible = expanded) {
            Text(
                "Check all app hashes",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1
            )
        }
    }
}

/** Filter über der Liste. Bewusst nur Zustände, keine Bewertung. */
enum class AppFilter(val label: String) {
    ALL("All"),
    UNCHECKED("Unchecked"),
    UNKNOWN("Unknown"),
    VETOES("Vetoes")
}

/** Zeigt, was vom Tageskontingent übrig ist – und was ein voller Lauf davon kosten würde. */
@Composable
private fun QuotaChip(used: Int, pendingApps: Int, estimateMinutes: Int) {
    val remaining = ApiBudgetRepository.remaining(used, LocalDailyLimit.current)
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
                    append("$used / ${LocalDailyLimit.current} requests today")
                    if (pendingApps > 0) {
                        append(" · $pendingApps ")
                        append(if (pendingApps == 1) "app" else "apps")
                        append(" left")
                        if (estimateMinutes >= 1) append(", about $estimateMinutes min")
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
                    "Show system apps",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    "Only for looking. They are never part of a bulk check, and a system APK " +
                        "is never uploaded.",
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
            AppStatus("System app", neutral, onNeutral, Icons.Default.Shield, 0f)

        record == null ->
            AppStatus("Not checked", neutral, onNeutral, Icons.Default.Shield, 0f)

        record.outcome == AppScanOutcome.UNKNOWN -> AppStatus(
            "Not on VirusTotal",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Default.Info,
            0.3f
        )

        record.malicious > 0 -> AppStatus(
            "${record.malicious} of ${record.total} malicious",
            e.dangerContainer, e.onDangerContainer, Icons.Default.GppBad, 0.85f
        )

        record.suspicious > 0 -> AppStatus(
            "${record.suspicious} of ${record.total} suspicious",
            e.warningContainer, e.onWarningContainer, Icons.Default.GppMaybe, 0.7f
        )

        // Bekannt, aber (noch) ohne Engine-Ergebnisse.
        record.total == 0 ->
            AppStatus("No verdict yet", neutral, onNeutral, Icons.Default.Shield, 0f)

        else -> AppStatus(
            "No vetoes",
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
                        record?.let { append(" · checked ${relativeTime(it.checkedAt)}") }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                Icons.Default.Info,
                contentDescription = "Details",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** "vor 5 Minuten" ohne Bibliothek – grob reicht hier völlig. */
private fun relativeTime(epochMillis: Long): String {
    val minutes = ((System.currentTimeMillis() - epochMillis) / 60_000L).coerceAtLeast(0)
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 60 * 24 -> "${minutes / 60} h ago"
        else -> "${minutes / (60 * 24)} d ago"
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
        title = { Text("Check all app hashes?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Veto sends only the SHA-256 of each APK and asks whether VirusTotal " +
                        "already knows it. No file is uploaded, not even an unknown one.",
                    style = MaterialTheme.typography.bodyMedium
                )
                when {
                    !apiKeySaved -> Text(
                        "Add your VirusTotal API key in Settings first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )

                    planned <= 0 -> Text(
                        "Nothing to do: every app already has a current result.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    else -> {
                        Text(
                            buildString {
                                append("$planned ")
                                append(if (planned == 1) "app" else "apps")
                                append(", so $planned of your ${LocalDailyLimit.current} ")
                                append("daily requests. The free key allows ")
                                append("${ApiBudgetRepository.PER_MINUTE_LIMIT} per minute, so this takes ")
                                append(
                                    when {
                                        estimateMinutes < 1 -> "well under a minute."
                                        estimateMinutes == 1 -> "about a minute."
                                        else -> "about $estimateMinutes minutes."
                                    }
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "It keeps running in a notification if you leave the app, and you " +
                                "can stop it at any time. Everything found so far is kept.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (remainingRequests < LOW_BUDGET) {
                            Text(
                                "Only $remainingRequests requests are left today. The run stops " +
                                    "when they are used up and continues tomorrow.",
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
            ) { Text("Start") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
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
                    DetailRow("Package", app.packageName)
                    app.versionName?.let { DetailRow("Version", it) }
                    DetailRow("APK size", formatFileSize(app.apkSize))
                    record?.let {
                        DetailRow("SHA-256", it.sha256)
                        DetailRow("Checked", relativeTime(it.checkedAt))
                        if (it.outcome == AppScanOutcome.KNOWN && it.total > 0) {
                            DetailRow("Engines", "${it.flagged} of ${it.total} reported something")
                        }
                    }
                    if (app.isSystem) {
                        DetailRow("Type", "System app, never uploaded")
                    }
                }
            }

            GradientButton(
                text = when {
                    record?.outcome == AppScanOutcome.UNKNOWN -> "Analyze this app"
                    record == null -> "Scan this app"
                    else -> "Open the full report"
                },
                icon = Icons.Default.PlayArrow,
                enabled = apiKeySaved,
                onClick = onScan,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                when {
                    app.isSystem && record?.outcome == AppScanOutcome.UNKNOWN ->
                        "VirusTotal has no report for this system app, and a system APK is " +
                            "never uploaded, so there is nothing more to find."

                    record?.outcome == AppScanOutcome.UNKNOWN ->
                        "VirusTotal has no report for this APK. Getting one means uploading " +
                            "the whole file, which belongs to its developer. Veto asks before " +
                            "anything leaves your device."

                    else ->
                        "Looks up the APK by its hash and opens the full report. A file " +
                            "VirusTotal has never seen is never uploaded without asking."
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
                        "Checking ${state.done + 1} of ${state.total}",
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
                    Icon(Icons.Default.Clear, contentDescription = "Stop checking")
                }
            }
            LinearProgressIndicator(
                progress = {
                    if (state.total == 0) 0f else state.done.toFloat() / state.total.toFloat()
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
        StopReason.COMPLETED -> "All apps checked"
        StopReason.RUN_LIMIT -> "Paused after ${state.checked} apps"
        StopReason.DAILY_LIMIT -> "Daily request limit reached"
        StopReason.RATE_LIMITED -> "VirusTotal asked us to slow down"
        StopReason.NO_API_KEY -> "No API key saved"
        StopReason.CANCELLED -> "Stopped"
    }
    val detail = when (state.reason) {
        StopReason.NO_API_KEY -> "Add your VirusTotal key in Settings first."
        StopReason.DAILY_LIMIT ->
            "Your key allows ${LocalDailyLimit.current} requests a day. " +
                "${state.remainingApps} apps are left for tomorrow."

        StopReason.RATE_LIMITED ->
            "Nothing was lost. ${state.remainingApps} apps are left, try again in a minute."

        else -> buildString {
            append("${state.checked} checked")
            if (state.unknown > 0) append(", ${state.unknown} unknown to VirusTotal")
            if (state.flagged > 0) append(", ${state.flagged} with vetoes")
            if (state.failed > 0) append(", ${state.failed} could not be read")
            if (state.remainingApps > 0) append(". ${state.remainingApps} left")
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
                TextButton(onClick = onDismiss) { Text("Got it") }
            }
            if (onContinue != null) {
                GradientButton(
                    text = "Continue with the rest",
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
            "Your saved scans",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black
        )
        Text(
            text = if (apiKeySaved) {
                "Reopen any scan to automatically refresh it with the latest VirusTotal results."
            } else {
                "Add an API key to refresh on reopen — saved results still open from cache."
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
                    Text("No saved scans yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Open a result and tap the bookmark icon to save it here.",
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
    val verdictText = when {
        stats.malicious > 0 -> pluralStringResource(R.plurals.saved_vetoes, stats.malicious, stats.malicious)
        stats.suspicious > 0 -> pluralStringResource(R.plurals.saved_doubts, stats.suspicious, stats.suspicious)
        stats.total > 0 -> stringResource(R.string.saved_no_vetoes)
        else -> stringResource(R.string.saved_no_votes)
    }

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
                    contentDescription = "Delete saved scan",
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
    showCommunity: Boolean = true,
    onSetShowCommunity: (Boolean) -> Unit = {},
    wallpaperColors: Boolean = false,
    onSetWallpaperColors: (Boolean) -> Unit = {},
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
            "Configuration",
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
                        if (apiKeySaved) "API key configured ✅" else "API key missing ❌",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        if (apiKeySaved) "Your scan requests are authorized." else "No scans can run without a key.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        OutlinedTextField(
            value = keyInput,
            onValueChange = { keyInput = it },
            label = { Text("Enter a new VirusTotal API key") },
            placeholder = { Text("Paste your key here…") },
            modifier = Modifier.fillMaxWidth(),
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
                        contentDescription = if (keyVisible) "Hide" else "Show"
                    )
                }
            }
        )

        GradientButton(
            text = "Save API key",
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

        if (supportsWallpaperColors) {
            Text(
                stringResource(R.string.settings_appearance),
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
                        .toggleable(value = wallpaperColors, role = Role.Switch) {
                            triggerHaptic(view, HapticType.CLICK)
                            onSetWallpaperColors(it)
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.settings_wallpaper_colors),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            stringResource(R.string.settings_wallpaper_colors_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = wallpaperColors, onCheckedChange = null)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Report display preferences
        Text(
            "Report display",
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
                    Text("Show help icons", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Little “?” buttons on the results page that explain each section.",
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
            "Uploads",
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
                    Text("Ask before uploading", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        if (askBeforeUpload) {
                            "A file VirusTotal has never seen can only be analyzed by uploading it. " +
                                "You get asked first, every time."
                        } else {
                            "Unknown files are uploaded straight away, without asking. Uploads are " +
                                "shared with VirusTotal's partners and cannot be withdrawn."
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

        // Community: Stimmen kommen mit dem Bericht, Kommentare nur auf Knopfdruck.
        Text(
            "Reports",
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
                    Text("Community votes & comments", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Shows how VirusTotal users voted, and a button to load their comments. " +
                            "Comments are only fetched when you tap it, and each load uses one request.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showCommunity,
                    onCheckedChange = {
                        triggerHaptic(view, HapticType.CLICK)
                        onSetShowCommunity(it)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // App-Liste aufräumen: Chromes Webseiten-Verknüpfungen sind keine echten Apps.
        Text(
            "App list",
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
                        "Hide web app shortcuts",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        buildString {
                            append("Shortcuts Chrome creates for “add to home screen”. ")
                            append("They are not real apps and VirusTotal has nothing on them.")
                            if (webApkCount > 0) {
                                append(" Currently ")
                                append(if (hideWebApks) "hiding" else "showing")
                                append(" $webApkCount.")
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
            "How to get your key",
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
                    "Create a free VirusTotal account, then open your profile menu (top-right) and choose “API key”. Copy the key shown there and paste it above.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Note: the free key allows up to 4 lookups per minute by default.",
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
                    Text("Get your API key", fontWeight = FontWeight.Bold)
                }
            }
        }

        SupportSection()
    }
}