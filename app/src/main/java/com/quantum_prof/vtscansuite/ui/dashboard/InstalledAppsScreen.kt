// ui/dashboard/InstalledAppsScreen.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.ui.components.StaggeredReveal
import com.quantum_prof.vtscansuite.ui.components.TopFadeHeight
import com.quantum_prof.vtscansuite.ui.components.fadesOutBelow
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
import com.quantum_prof.vtscansuite.ui.wording.words
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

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

    val words = words()
    val pendingCount = ring?.pending ?: 0

    val found = remember(apps, searchQuery) {
        apps.filter { app ->
            searchQuery.isBlank() ||
                app.name.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true) ||
                app.versionName?.contains(searchQuery, ignoreCase = true) == true
        }
    }
    // Die Zahl im Filter ist genau das, was dahinter zu sehen ist, auch während einer Suche.
    val counts = remember(found, records) { found.groupingBy { voteOf(recordFor(it)) }.eachCount() }
    val hasDoubts = remember(apps, records) { apps.any { voteOf(recordFor(it)) == Vote.DOUBT } }
    val visibleApps = remember(found, filter, records) {
        found
            .filter { filter.accepts(recordFor(it)) }
            // Treffer nach oben: sonst verschwinden sie irgendwo im Alphabet.
            .sortedWith(
                compareByDescending<InstalledApp> { (recordFor(it)?.flagged ?: 0) > 0 }
                    .thenBy { it.isSystem }
                    .thenBy { it.name.lowercase() }
            )
    }

    val revealed = remember { mutableStateMapOf<String, Boolean>() }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val isFarDown by remember { derivedStateOf { list.firstVisibleItemIndex >= FAR_DOWN } }
    // Der Abschluss eines Laufs steht über der Liste: So viel Platz bekommt sie unten dazu.
    var bannerHeight by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = onRefreshApps,
            modifier = Modifier.fillMaxSize()
        ) {
            // Alles scrollt mit – nur die Filter bleiben oben kleben, damit die Liste
            // möglichst viel Platz bekommt.
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 88.dp + bannerHeight)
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

                // Nach einem Lauf bietet schon die Meldung unten an, weiterzumachen.
                if (bulkCheck !is BulkCheckState.Finished && (pendingCount > 0 || bulkCheck is BulkCheckState.Running)) {
                    item(key = "check") {
                        BulkCheckControl(
                            state = bulkCheck,
                            pendingApps = pendingCount,
                            requestsUsedToday = requestsUsedToday,
                            onStart = onRequestBulkRun,
                            onCancel = onCancelBulkCheck,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }

                item(key = "quota") {
                    Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                        QuotaChip(
                            used = requestsUsedToday,
                            pendingApps = pendingCount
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
                    val chips = rememberScrollState()
                    val places = remember { mutableStateMapOf<AppFilter, IntRange>() }
                    val chosen = places[filter]
                    val margin = with(LocalDensity.current) { 24.dp.roundToPx() }
                    // Der gewählte Filter ist immer ganz zu sehen, auch der von der Startseite mitgebrachte.
                    LaunchedEffect(chosen, chips.viewportSize) {
                        if (chosen == null || chips.viewportSize == 0) return@LaunchedEffect
                        val last = chosen.last + 2 * margin - chips.viewportSize
                        if (chips.value > chosen.first) chips.animateScrollTo(chosen.first)
                        else if (chips.value < last) chips.animateScrollTo(last)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fadesOutBelow(12.dp)
                            .horizontalScroll(chips)
                            // Angeheftet liegen die Filter unter dem Verlauf der Kopfleiste.
                            .padding(start = 24.dp, end = 24.dp, top = TopFadeHeight - 4.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppFilter.entries.forEach { option ->
                            // Selten gebraucht: nur da, wenn es solche Apps gibt.
                            if (option == AppFilter.DOUBTS && !hasDoubts && filter != option) return@forEach
                            val count = if (option.vote == null) found.size else counts[option.vote] ?: 0
                            FilterChip(
                                selected = filter == option,
                                modifier = Modifier.onPlaced {
                                    val left = it.positionInParent().x.roundToInt()
                                    places[option] = left..left + it.size.width
                                },
                                onClick = {
                                    triggerHaptic(view, HapticType.CLICK)
                                    filter = option
                                },
                                label = {
                                    val name = words.filter(option.vote)
                                    Text(if (isLoading) name else stringResource(R.string.filter_count, name, count))
                                },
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EmptyRing(96.dp)
                            Text(
                                when {
                                    apps.isEmpty() -> stringResource(R.string.apps_empty)
                                    found.isEmpty() -> stringResource(R.string.apps_empty_search)
                                    else -> words.emptyFilter(filter.vote)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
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

        // Was über der Liste schwebt: der Weg zurück und die Meldung nach einem Lauf.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedVisibility(
                visible = isFarDown,
                enter = fadeIn() + scaleIn(initialScale = 0.8f),
                exit = fadeOut() + scaleOut(targetScale = 0.8f)
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        triggerHaptic(view, HapticType.CLICK)
                        scope.launch { list.backToTop() }
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = stringResource(R.string.back_to_top))
                }
            }

            if (bulkCheck is BulkCheckState.Finished) {
                DisposableEffect(Unit) { onDispose { bannerHeight = 0.dp } }
                BulkFinishedBanner(
                    state = bulkCheck,
                    onContinue = if (bulkCheck.remainingApps > 0 && apiKeySaved) {
                        {
                            triggerHaptic(view, HapticType.CLICK)
                            onRequestBulkRun()
                        }
                    } else null,
                    onDismiss = {
                        triggerHaptic(view, HapticType.CLICK)
                        onAcknowledgeBulkCheck()
                    },
                    modifier = Modifier.onSizeChanged { bannerHeight = with(density) { it.height.toDp() } }
                )
            }
        }
    }

    // Deinstalliert: Zu dieser App gibt es nichts mehr zu zeigen.
    LaunchedEffect(apps) { if (!isLoading && detailApp !in apps) detailApp = null }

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

/** Ab dieser Zeile lohnt sich der Knopf nach oben: Der Kopf und die ersten Apps sind dann weg. */
private const val FAR_DOWN = 8

/** Von ganz unten erst in die Nähe springen: Alle Zeilen dazwischen zu zeigen, dauerte zu lange. */
private suspend fun LazyListState.backToTop() {
    if (firstVisibleItemIndex > 2 * FAR_DOWN) scrollToItem(2 * FAR_DOWN)
    if (ValueAnimator.areAnimatorsEnabled()) animateScrollToItem(0) else scrollToItem(0)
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
