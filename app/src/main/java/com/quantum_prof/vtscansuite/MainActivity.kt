// MainActivity.kt
package com.quantum_prof.vtscansuite

import android.view.View
import android.view.ViewTreeObserver
import com.quantum_prof.vtscansuite.share.isForeignShare
import android.net.Uri
import android.widget.Toast
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardSubScreen
import com.quantum_prof.vtscansuite.ui.dashboard.currentFor
import com.quantum_prof.vtscansuite.ui.dashboard.appsOrEmpty
import com.quantum_prof.vtscansuite.ui.wording.Words
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import android.Manifest
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Patterns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.quantum_prof.vtscansuite.scan.ScanNotifications
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.CompositionLocalProvider
import com.quantum_prof.vtscansuite.scan.Refresh
import com.quantum_prof.vtscansuite.ui.components.votering.LocalRingTravel
import com.quantum_prof.vtscansuite.ui.components.votering.RingTravel
import com.quantum_prof.vtscansuite.ui.wording.LocalWording
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardScreen
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardState
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardViewModel
import com.quantum_prof.vtscansuite.ui.intro.IntroScreen
import com.quantum_prof.vtscansuite.ui.results.ResultsScreen
import com.quantum_prof.vtscansuite.ui.results.DomainInfo
import com.quantum_prof.vtscansuite.ui.results.CommentsInfo
import com.quantum_prof.vtscansuite.ui.results.rememberVerdictReveal
import com.quantum_prof.vtscansuite.ui.theme.VTExpressTheme
import com.quantum_prof.vtscansuite.ui.theme.fadeThrough
import com.quantum_prof.vtscansuite.ui.util.triggerScanComplete
import com.quantum_prof.vtscansuite.ui.components.votering.toTally
import dagger.hilt.android.AndroidEntryPoint

@OptIn(ExperimentalSharedTransitionApi::class)
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: DashboardViewModel by viewModels()

    /** Unterseite, die das Widget verlangt hat, bis das Dashboard sie öffnet. */
    private var opening by mutableStateOf<DashboardSubScreen?>(null)

    /** Etwas Neues kam herein, während noch ein Bericht offen war. */
    private var leaveReport by mutableStateOf(false)

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* optional */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Nach einer Drehung oder aus den letzten Apps ist es kein neuer Auftrag.
        val isNew = savedInstanceState == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0
        if (isNew) handleIntent(intent)
        requestNotificationPermissionIfNeeded()
        holdSplashUntilRead()

        setContent {
            val wallpaperColors = viewModel.wallpaperColors.collectAsState().value ?: return@setContent
            val wording = viewModel.wording.collectAsState().value ?: return@setContent
            val hasKey = viewModel.hasKey.collectAsState().value ?: return@setContent
            VTExpressTheme(dynamicColor = wallpaperColors) { CompositionLocalProvider(LocalWording provides wording) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val uiState by viewModel.uiState.collectAsState()
                    val appList by viewModel.appList.collectAsState()
                    val clipboardUrl by viewModel.clipboardUrl.collectAsState()
                    val savedScans by viewModel.savedScans.collectAsState()
                    val showHelp by viewModel.showHelp.collectAsState()
                    val askBeforeUpload by viewModel.askBeforeUpload.collectAsState()
                    val appRecords by viewModel.appRecords.collectAsState()
                    val bulkCheck by viewModel.bulkCheck.collectAsState()
                    val requestsUsedToday by viewModel.requestsUsedToday.collectAsState()
                    val showSystemApps by viewModel.showSystemApps.collectAsState()
                    val hideWebApks by viewModel.hideWebApks.collectAsState()
                    val webApkCount by viewModel.webApkCount.collectAsState()
                    val unofficialBuild by viewModel.unofficialBuild.collectAsState()
                    val dailyLimit by viewModel.dailyLimit.collectAsState()
                    val domainInfo by viewModel.domainInfo.collectAsState()
                    val showCommunity by viewModel.showCommunity.collectAsState()
                    val comments by viewModel.comments.collectAsState()
                    val showColorNotice by viewModel.showColorNotice.collectAsState()
                    val showRingHint by viewModel.showRingHint.collectAsState()
                    val context = LocalContext.current

                    // Nur Fehler melden sich hier. Ein Ergebnis ist erst mit dem Urteil zu spüren.
                    LaunchedEffect(uiState) {
                        if (uiState is DashboardState.Error) triggerScanComplete(context, success = false)
                    }

                    // Lokaler State zur Steuerung der Bildschirmnavigation
                    var showIntro by rememberSaveable { mutableStateOf(!hasKey) }
                    // Nach einer Drehung ist das Ergebnis noch da: gleich zeigen, ohne Umweg.
                    val finished = remember { viewModel.uiState.value as? DashboardState.Success }
                    var activeReport by remember { mutableStateOf(finished?.report) }
                    var activeLabel by remember { mutableStateOf(finished?.label.orEmpty()) }
                    var announce by remember {
                        mutableStateOf(finished != null && viewModel.claimAnnouncement(finished))
                    }

                    LaunchedEffect(opening, leaveReport) {
                        if (opening == null && !leaveReport) return@LaunchedEffect
                        if (opening != null) showIntro = false
                        if (activeReport != null) {
                            activeReport = null
                            viewModel.clearDomainInfo()
                            // Ein neuer Scan läuft schon weiter, ein alter Bericht wird geschlossen.
                            if (viewModel.uiState.value is DashboardState.Success) viewModel.resetState()
                        }
                        leaveReport = false
                    }

                    // Der Bericht, dessen Ring zwischen Liste und Bericht reist, und ob er gerade
                    // stattdessen aus dem Scan-Fenster kommt.
                    var travellingReport by remember { mutableStateOf(finished?.report?.data?.id) }
                    var comesFromScan by remember { mutableStateOf(false) }

                    // Ein gespeicherter Bericht steht sofort da; eine neuere Fassung ersetzt ihn.
                    val success = uiState as? DashboardState.Success
                    // Beim Zurückgehen ist der Zustand schon weg, der Bericht aber noch zu sehen.
                    var refresh by remember { mutableStateOf(Refresh.DONE) }
                    LaunchedEffect(success) {
                        if (success != null) refresh = success.refresh
                        if (success != null && activeReport != null) activeReport = success.report
                    }

                    // Hält den Zustand des Dashboards (Unterseite, Suche, Filter, Scrollposition),
                    // während ein Bericht offen ist. AnimatedContent entfernt das Dashboard sonst
                    // ganz aus der Komposition, und "Zurück" landete wieder auf der Startseite (#7).
                    val dashboardStateHolder = rememberSaveableStateHolder()

                    val report = activeReport
                    val topScreen: TopScreen = when {
                        showIntro -> TopScreen.Intro
                        report != null -> TopScreen.Results(report, activeLabel)
                        else -> TopScreen.Dashboard
                    }

                    SharedTransitionLayout { AnimatedContent(
                        targetState = topScreen,
                        contentKey = { it.order }, // Übergang nur bei echtem Screen-Wechsel
                        transitionSpec = { fadeThrough() },
                        label = "topNav"
                    ) { screen ->
                        val travel = remember(travellingReport) {
                            RingTravel(this@SharedTransitionLayout, this@AnimatedContent, travellingReport)
                        }
                        CompositionLocalProvider(LocalRingTravel provides travel) { when (screen) {
                            TopScreen.Intro -> IntroScreen(
                                onSaveApiKey = { viewModel.saveApiKey(it) },
                                onContinue = { showIntro = false }
                            )
                            is TopScreen.Results -> {
                                // Link-Berichte: Domain dazu laden (einmal je Domain und Sitzung).
                                LaunchedEffect(screen.report.data.id) { viewModel.loadDomainFor(screen.report) }
                                val reportDomain = DomainInfo.hostOf(screen.report.data.attributes.url)
                                val attr = screen.report.data.attributes
                                // Angekommen: Zurück geht es zur Liste, nicht ins Scan-Fenster.
                                val arrived = transition.currentState == EnterExitState.Visible
                                LaunchedEffect(arrived) { if (arrived) comesFromScan = false }
                                val reveal = rememberVerdictReveal(
                                    animate = announce,
                                    ready = arrived,
                                    tally = attr.lastAnalysisStats.toTally()
                                )
                                ResultsScreen(
                                    reveal = reveal,
                                    ringModifier = if (comesFromScan) travel.fromScan()
                                    else travel.fromList(screen.report.data.id),
                                    refresh = success?.refresh ?: refresh,
                                    showRingHint = showRingHint,
                                    onRingHintShown = { viewModel.markRingHintSeen() },
                                    report = screen.report,
                                    label = screen.label,
                                    domainInfo = domainInfo?.takeIf { it.domain == reportDomain },
                                    isSaved = savedScans.any { it.id == screen.report.data.id },
                                    onToggleSave = { viewModel.toggleSave(screen.report, screen.label) },
                                    onBackClick = {
                                        activeReport = null
                                        viewModel.clearDomainInfo()
                                        viewModel.resetState() // Setzt Dashboard zurück auf Idle
                                    },
                                    showHelp = showHelp,
                                    showCommunity = showCommunity,
                                    comments = comments[screen.report.data.id] ?: CommentsInfo.NotLoaded,
                                    onLoadComments = { viewModel.loadComments(screen.report) },
                                    installedApp = remember(appList, appRecords, screen.report.data.id) {
                                        appList.appsOrEmpty.find {
                                            appRecords.currentFor(it)?.sha256.equals(screen.report.data.id, ignoreCase = true)
                                        }
                                    }
                                )
                            }
                            TopScreen.Dashboard -> dashboardStateHolder.SaveableStateProvider("dashboard") { DashboardScreen(
                                state = uiState,
                                appList = appList,
                                clipboardUrl = clipboardUrl,
                                apiKeySaved = hasKey,
                                savedScans = savedScans,
                                onAppSelected = { app -> if (!viewModel.scanApp(app)) sayBusy() },
                                loadIcon = viewModel.loadAppIcon,
                                hideWebApks = hideWebApks,
                                onSetHideWebApks = { viewModel.setHideWebApks(it) },
                                webApkCount = webApkCount,
                                onManualScan = { url -> if (!viewModel.scanUrl(url)) sayBusy() },
                                onCustomFileSelected = { uri -> if (!viewModel.scanUri(uri)) sayBusy() },
                                onSaveApiKey = { newKey -> viewModel.saveApiKey(newKey) },
                                onOpenSavedScan = { saved ->
                                    travellingReport = saved.id
                                    if (!viewModel.openSavedScan(saved)) sayBusy()
                                },
                                onDeleteSavedScan = { saved -> viewModel.deleteSavedScan(saved) },
                                onRestoreSavedScan = { saved -> viewModel.restoreSavedScan(saved) },
                                onNavigateToResults = { success ->
                                    announce = viewModel.claimAnnouncement(success)
                                    activeReport = success.report
                                    travellingReport = success.report.data.id
                                    comesFromScan = success.isNew
                                    activeLabel = success.label
                                },
                                onDismissError = { viewModel.resetState() },
                                showHelp = showHelp,
                                onSetShowHelp = { viewModel.setShowHelp(it) },
                                onConfirmUpload = { viewModel.confirmUpload() },
                                onDeclineUpload = { viewModel.declineUpload() },
                                onCancelScan = { viewModel.cancelScan() },
                                onRetryScan = { viewModel.retryScan() },
                                onSetWording = { viewModel.setWording(it) },
                                askBeforeUpload = askBeforeUpload,
                                onSetAskBeforeUpload = { viewModel.setAskBeforeUpload(it) },
                                showCommunity = showCommunity,
                                onSetShowCommunity = { viewModel.setShowCommunity(it) },
                                wallpaperColors = wallpaperColors,
                                onSetWallpaperColors = { viewModel.setWallpaperColors(it) },
                                showColorNotice = showColorNotice,
                                onDismissColorNotice = { viewModel.dismissColorNotice() },
                                appRecords = appRecords,
                                bulkCheck = bulkCheck,
                                requestsUsedToday = requestsUsedToday,
                                dailyLimit = dailyLimit,
                                showSystemApps = showSystemApps,
                                onSetShowSystemApps = { viewModel.setShowSystemApps(it) },
                                onCheckAllHashes = { viewModel.checkAllHashes() },
                                onCancelBulkCheck = { viewModel.cancelBulkCheck() },
                                onAcknowledgeBulkCheck = { viewModel.acknowledgeBulkCheck() },
                                onRefreshApps = { viewModel.refreshApps() },
                                unofficialBuild = unofficialBuild,
                                onDismissUnofficialBuild = { viewModel.dismissUnofficialBuildNotice() },
                                opening = opening,
                                onOpened = { opening = null }
                            ) }
                        } }
                    } }
                }
            } }
        }
    }

    /**
     * Das Startbild von Android bleibt stehen, bis Farben, Wortwahl und Schlüssel gelesen sind.
     * Gewartet wird nur darauf, nie auf die Animation.
     */
    private fun holdSplashUntilRead() {
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                val isRead = viewModel.wallpaperColors.value != null && viewModel.wording.value != null &&
                    viewModel.hasKey.value != null
                if (isRead) content.viewTreeObserver.removeOnPreDrawListener(this)
                return isRead
            }
        })
    }

    override fun onStart() {
        super.onStart()
        isVisible = true
    }

    override fun onStop() {
        isVisible = false
        super.onStop()
    }

    companion object {
        /** Wege aus dem Widget. */
        const val ACTION_OPEN_APPS = "com.quantum_prof.vtscansuite.OPEN_APPS"
        const val ACTION_OPEN_LINK = "com.quantum_prof.vtscansuite.OPEN_LINK"
        const val ACTION_OPEN_FILE = "com.quantum_prof.vtscansuite.OPEN_FILE"

        /** Ob die App gerade zu sehen ist. Dann braucht ein Ergebnis keine Benachrichtigung. */
        @Volatile
        var isVisible = false
            private set
    }

    override fun onResume() {
        super.onResume()
        // Ergebnis-Notification entfernen, sobald der Nutzer in der App ist
        ScanNotifications.cancelResult(this)
        // Vielleicht kommt der Nutzer gerade vom Deinstallieren zurück.
        viewModel.noticeUninstalled()
    }

    /**
     * Die Zwischenablage erst lesen, wenn das Fenster den Fokus hat. In onResume ist er
     * noch nicht da, und Android verweigert den Zugriff dann wortlos ("application is not
     * in focus") – der Vorschlag aus der Zwischenablage blieb deshalb manchmal aus.
     */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) checkClipboardForUrl()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_SEND -> handleShared(intent)
            ACTION_OPEN_APPS -> opening = DashboardSubScreen.InstalledApps
            ACTION_OPEN_LINK -> opening = DashboardSubScreen.UrlScan
            ACTION_OPEN_FILE -> opening = DashboardSubScreen.CustomFileScan
        }
    }

    /** Ein geteilter Link geht vor: Browser legen ihm manchmal ein Bildschirmfoto bei. */
    private fun handleShared(intent: Intent) {
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
        val file = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        val started = when {
            intent.type == "text/plain" && !text.isNullOrEmpty() && Patterns.WEB_URL.matcher(text).matches() ->
                viewModel.scanUrl(text)
            file == null -> return
            !isForeignShare(file, packageName) -> {
                Toast.makeText(this, R.string.file_unreadable, Toast.LENGTH_LONG).show()
                return
            }
            else -> viewModel.scanUri(file, isShared = true)
        }
        leaveReport = true
        if (!started) sayBusy()
    }

    /** Es läuft schon ein Scan, vielleicht im Hintergrund. */
    private fun sayBusy() {
        lifecycleScope.launch {
            val wording = viewModel.wording.filterNotNull().first()
            Toast.makeText(this@MainActivity, Words(resources, wording).scanBusy, Toast.LENGTH_LONG).show()
        }
    }

    private fun checkClipboardForUrl() {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        if (clipboard.hasPrimaryClip()) {
            val clipData = clipboard.primaryClip
            if (clipData != null && clipData.itemCount > 0) {
                val text = clipData.getItemAt(0).text?.toString() ?: ""
                if (Patterns.WEB_URL.matcher(text).matches()) {
                    viewModel.updateClipboardUrl(text)
                    return
                }
            }
        }
        viewModel.updateClipboardUrl(null)
    }
}

/** Top-Level-Ziele für den animierten Bildschirmwechsel. `order` dient als Übergangs-Key. */
private sealed interface TopScreen {
    val order: Int

    data object Intro : TopScreen {
        override val order = 0
    }

    data object Dashboard : TopScreen {
        override val order = 1
    }

    data class Results(val report: FileReportResponse, val label: String) : TopScreen {
        override val order = 2
    }
}