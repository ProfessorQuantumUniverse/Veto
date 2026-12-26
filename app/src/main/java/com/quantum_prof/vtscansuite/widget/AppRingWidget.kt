// widget/AppRingWidget.kt
package com.quantum_prof.vtscansuite.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Der App-Ring auf dem Startbildschirm. Er zeigt nur, was schon gespeichert ist: keine Anfragen,
 * kein eigener Takt, keine App-Namen. Neu gezeichnet wird nach Prüfungen, nach dem Deinstallieren
 * einer App und wenn sich die Sprache der Ergebnisse ändert, siehe [WidgetUpdater].
 */
class AppRingWidget : AppWidgetProvider() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Parts {
        fun updater(): WidgetUpdater
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = redraw(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        redraw(context)

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        // Auch wer eine App außerhalb von Veto entfernt, soll sie hier nicht mehr mitgezählt sehen.
        if (intent.action == Intent.ACTION_PACKAGE_FULLY_REMOVED) redraw(context)
    }

    private fun redraw(context: Context) {
        val pending: BroadcastReceiver.PendingResult? = goAsync()
        val updater = EntryPointAccessors.fromApplication(context.applicationContext, Parts::class.java).updater()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                // Lässt sich gerade nichts lesen, bleibt das alte Bild stehen.
                runCatching { updater.update() }
            } finally {
                pending?.finish()
            }
        }
    }
}
