// ui/components/votering/VoteBar.kt
package com.quantum_prof.vtscansuite.ui.components.votering

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val BAR = 18.dp
private val VETO_RISE = 8.dp
private val DOUBT_RISE = 4.dp
private val CORNER = 1.5.dp
private val LEAST = 5.dp
private val GAP = 2.dp

/**
 * Alle Stimmen in einem Balken, gezeichnet wie der aufgerollte Ring: Vetos und Verdachtsfälle
 * stehen heraus, Enthaltungen sind nur Kontur. Vorgelesen wird die Legende darunter.
 */
@Composable
fun VoteBar(counts: List<Pair<Vote, Int>>, modifier: Modifier = Modifier, colors: VoteRingColors = VoteRingDefaults.engines()) =
    Canvas(modifier.fillMaxWidth().height(BAR + VETO_RISE)) {
        val shown = counts.filter { it.second > 0 }
        val widths = barWidths(shown.map { it.second }, size.width - GAP.toPx() * (shown.size - 1), LEAST.toPx())
        var left = 0f
        shown.forEachIndexed { i, (vote, _) ->
            drawBlock(vote, colors, left, widths[i])
            left += widths[i] + GAP.toPx()
        }
    }

/** Das Zeichen einer Stimme in der Legende: ein einzelnes Segment. */
@Composable
fun VoteMark(vote: Vote, modifier: Modifier = Modifier, colors: VoteRingColors = VoteRingDefaults.engines()) =
    Canvas(modifier.size(7.dp, BAR + VETO_RISE)) { drawBlock(vote, colors, 0f, size.width) }

private fun DrawScope.drawBlock(vote: Vote, colors: VoteRingColors, left: Float, width: Float) {
    val rise = when (vote) {
        Vote.VETO -> VETO_RISE
        Vote.DOUBT -> DOUBT_RISE
        else -> 0.dp
    }.toPx()
    val top = VETO_RISE.toPx() - rise
    // Einwände wachsen hier nach oben, statt sich zu verschieben: Unten schließt alles bündig ab.
    val line = if (vote == Vote.ABSTAINED) 1.dp.toPx() else 0f
    drawRoundRect(
        colors.of(vote),
        Offset(left + line / 2, top + line / 2),
        Size(width - line, BAR.toPx() + rise - line),
        CornerRadius(CORNER.toPx()),
        style = if (line > 0f) Stroke(line) else Fill
    )
}

/** Breiten nach Anteil, aber nie unter [least]: Auch eine von 93 Stimmen ist zu sehen. */
internal fun barWidths(counts: List<Int>, width: Float, least: Float): List<Float> {
    var small = emptySet<Int>()
    while (true) {
        val rest = width - small.size * least
        val votes = counts.filterIndexed { i, _ -> i !in small }.sum().coerceAtLeast(1)
        val widths = counts.mapIndexed { i, n -> if (i in small) least else rest * n / votes }
        val tooSmall = widths.indices.filter { it !in small && widths[it] < least }
        if (tooSmall.isEmpty() || small.size == counts.size) return widths
        small = small + tooSmall
    }
}
