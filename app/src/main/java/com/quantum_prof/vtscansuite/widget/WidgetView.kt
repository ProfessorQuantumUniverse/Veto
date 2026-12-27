// widget/WidgetView.kt
package com.quantum_prof.vtscansuite.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.text.format.DateUtils
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.StringRes
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.quantum_prof.vtscansuite.MainActivity
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.ui.components.votering.Ballot
import com.quantum_prof.vtscansuite.ui.components.votering.OPEN_SEATS
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.VoteRingColors
import com.quantum_prof.vtscansuite.ui.components.votering.drawVotes
import com.quantum_prof.vtscansuite.ui.dashboard.AppRingState
import com.quantum_prof.vtscansuite.ui.theme.DangerDark
import com.quantum_prof.vtscansuite.ui.theme.DangerLight
import com.quantum_prof.vtscansuite.ui.theme.OutlineDark
import com.quantum_prof.vtscansuite.ui.theme.OutlineLight
import com.quantum_prof.vtscansuite.ui.theme.PrimaryDark
import com.quantum_prof.vtscansuite.ui.theme.PrimaryLight
import com.quantum_prof.vtscansuite.ui.theme.WarningDark
import com.quantum_prof.vtscansuite.ui.theme.WarningLight
import com.quantum_prof.vtscansuite.ui.wording.Wording
import com.quantum_prof.vtscansuite.ui.wording.Words

/** @param lastCheck wann zuletzt eine der installierten Apps geprüft wurde. */
data class WidgetState(
    val ring: AppRingState,
    val lastCheck: Long?,
    val hasKey: Boolean,
    val wording: Wording
)

/** Baut das Widget. Ob hell oder dunkel, entscheidet der Startbildschirm über die Ressourcen. */
class WidgetView(private val context: Context, private val state: WidgetState) {
    private val words = Words(context.resources, state.wording)
    private val ring = state.ring
    private val ballots =
        if (state.hasKey && ring.apps > 0) ring.ballots else List(OPEN_SEATS) { Ballot("", Vote.OPEN) }
    private val light by lazy { draw(VoteRingColors(PrimaryLight, PrimaryLight, WarningLight, DangerLight, OutlineLight, OutlineLight)) }
    private val dark by lazy { draw(VoteRingColors(PrimaryDark, PrimaryDark, WarningDark, DangerDark, OutlineDark, OutlineDark)) }

    fun remoteViews(options: Bundle?): RemoteViews =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RemoteViews(
                mapOf(SizeF(110f, 110f) to small(), SizeF(WIDE, 110f) to wide(isTall = false), SizeF(WIDE, TALL) to wide())
            )
        } else {
            val width = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 0
            val height = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) ?: 0
            if (width >= WIDE) wide(isTall = height >= TALL) else small()
        }

    fun small() = filled(R.layout.widget_small, isRoomy = false)

    fun wide(isTall: Boolean = true) = filled(R.layout.widget_wide, isRoomy = isTall).apply {
        // Ohne Schlüssel ließe sich dort nichts prüfen.
        setViewVisibility(R.id.widget_ways, if (state.hasKey) View.VISIBLE else View.GONE)
        setOnClickPendingIntent(R.id.widget_link, open(MainActivity.ACTION_OPEN_LINK))
        setOnClickPendingIntent(R.id.widget_file, open(MainActivity.ACTION_OPEN_FILE))
    }

    /** @param isRoomy Platz für die ganze Aufzählung statt nur für das Wichtigste. */
    private fun filled(layout: Int, isRoomy: Boolean) = RemoteViews(context.packageName, layout).apply {
        val numbers = numbers(if (isRoomy) R.string.widget_numbers else R.string.widget_numbers_short)
        val wraps = isRoomy || numbers == null
        setImageViewBitmap(R.id.widget_ring_light, light)
        setImageViewBitmap(R.id.widget_ring_dark, dark)
        setTextViewText(if (wraps) R.id.widget_message else R.id.widget_headline, headline(short = !isRoomy))
        setViewVisibility(R.id.widget_message, if (wraps) View.VISIBLE else View.GONE)
        setViewVisibility(R.id.widget_headline, if (wraps) View.GONE else View.VISIBLE)
        setTextViewText(R.id.widget_numbers, numbers)
        setViewVisibility(R.id.widget_numbers, if (numbers == null) View.GONE else View.VISIBLE)
        setContentDescription(android.R.id.background, listOfNotNull(headline(short = false), numbers(R.string.widget_numbers)).joinToString(". "))
        setOnClickPendingIntent(android.R.id.background, open(MainActivity.ACTION_OPEN_APPS.takeIf { state.hasKey }))
    }

    /** Wie auf der Startseite. Im kleinen Widget nur das Wichtigste davon. */
    private fun headline(short: Boolean): String {
        if (!state.hasKey) return context.getString(R.string.app_ring_no_key)
        if (ring.apps == 0) return context.getString(R.string.app_ring_empty)
        if (ring.checked == 0) return context.getString(R.string.app_ring_unchecked)
        val parts = buildList {
            if (ring.vetoes > 0) add(words.appsFlagged(ring.vetoes))
            if (ring.doubts > 0) add(words.appsSuspicious(ring.doubts))
            if (ring.unknown > 0) add(context.getString(R.string.app_ring_unknown, ring.unknown))
        }
        return if (parts.isEmpty()) words.appsClear else parts.take(if (short) 1 else 3).joinToString(" \u00b7 ")
    }

    /** Ein festes Datum: „vor 5 Minuten“ wäre nach einer Stunde falsch, denn nichts zeichnet es neu. */
    private fun numbers(@StringRes format: Int): String? {
        if (!state.hasKey || ring.checked == 0) return null
        val date = DateUtils.formatDateTime(
            context, state.lastCheck ?: return null, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
        )
        return context.getString(format, ring.checked, ring.apps, date)
    }

    private fun open(action: String?): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).setAction(action ?: Intent.ACTION_MAIN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun draw(colors: VoteRingColors): Bitmap {
        val density = context.resources.displayMetrics.density
        val side = (RING * density).toInt()
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        CanvasDrawScope().draw(
            Density(density), LayoutDirection.Ltr, Canvas(bitmap.asImageBitmap()), Size(side.toFloat(), side.toFloat())
        ) { drawVotes(ballots, colors) }
        return bitmap
    }

    private companion object {
        const val WIDE = 250f
        const val TALL = 150f
        const val RING = 132f
    }
}
