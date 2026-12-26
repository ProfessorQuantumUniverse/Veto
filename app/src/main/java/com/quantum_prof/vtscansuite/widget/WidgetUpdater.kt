// widget/WidgetUpdater.kt
package com.quantum_prof.vtscansuite.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.quantum_prof.vtscansuite.data.repository.AppScanCacheRepository
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import com.quantum_prof.vtscansuite.domain.usecase.ExtractApkUseCase
import com.quantum_prof.vtscansuite.ui.dashboard.appRingOf
import com.quantum_prof.vtscansuite.ui.dashboard.currentFor
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Liest die gespeicherten Ergebnisse und zeichnet alle Widgets neu. */
@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cache: AppScanCacheRepository,
    private val prefs: PrefsRepository,
    private val apps: ExtractApkUseCase
) {
    private val manager: AppWidgetManager? get() = AppWidgetManager.getInstance(context)

    private fun ids(): IntArray =
        manager?.getAppWidgetIds(ComponentName(context, AppRingWidget::class.java)) ?: IntArray(0)

    /** Folgt den gespeicherten Daten, solange der Prozess ohnehin läuft. */
    @OptIn(FlowPreview::class)
    suspend fun follow() {
        combine(
            cache.records,
            prefs.wordingFlow,
            prefs.hideWebApksFlow,
            prefs.apiKeyFlow.map { !it.isNullOrBlank() }
        ) { records, wording, hideWebApks, hasKey -> listOf(records, wording, hideWebApks, hasKey) }
            .distinctUntilChanged()
            // Beim Aufräumen und im Sammellauf ändert sich vieles kurz hintereinander.
            .debounce(1_000)
            .collect { runCatching { update() } }
    }

    suspend fun update() {
        val ids = ids()
        if (ids.isEmpty()) return
        val view = WidgetView(context, load())
        ids.forEach { id -> manager?.updateAppWidget(id, view.remoteViews(manager?.getAppWidgetOptions(id))) }
    }

    private suspend fun load(): WidgetState {
        val installed = apps.getInstalledApps(includeSystem = false, hideWebApks = prefs.hideWebApksFlow.first())
        val records = cache.records.first()
        return WidgetState(
            ring = appRingOf(installed, records),
            lastCheck = installed.mapNotNull { records.currentFor(it)?.checkedAt }.maxOrNull(),
            hasKey = !prefs.apiKeyFlow.first().isNullOrBlank(),
            wording = prefs.wordingFlow.first()
        )
    }
}
