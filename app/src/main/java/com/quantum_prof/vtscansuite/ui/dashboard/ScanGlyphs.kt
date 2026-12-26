// ui/dashboard/ScanGlyphs.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.ui.components.votering.segmentPath

/**
 * Die Zeichen der vier Wege, alle aus Stücken des Stimmenrings. Beim Drücken tut jedes, wofür
 * es steht: Die Glieder greifen ineinander, die Ecke der Datei knickt ein, die Apps rücken
 * auseinander, das gemerkte Ergebnis springt hoch.
 */
enum class ScanGlyph(internal val draw: DrawScope.(Color, Float) -> Unit) {
    Link({ color, press ->
        val reach = 9.5f - 2.5f * press
        arc(color, Offset(-reach, 0f), 8f, 14f, start = 45f + 60f, sweep = 270f)
        arc(color, Offset(reach, 0f), 8f, 14f, start = 285f, sweep = 270f)
    }),
    File({ color, press ->
        drawSheet(color, press)
    }),
    Apps({ color, press ->
        val spread = 2.5f * press
        repeat(8) { arc(color, Offset.Zero, 9f + spread, 18f + spread, it * 45f, 45f, gap = 3.5f) }
    }),
    Saved({ color, press ->
        arc(color, Offset.Zero, 11f, 18f, start = 62f, sweep = 326f)
        val jump = 5f + 3f * press
        arc(color, Offset.Zero, 11f + jump, 18f + jump, start = 30f, sweep = 30f)
    })
}

/**
 * Eine Datei: der Ring, zu einem Blatt gebogen. So dick wie die Ringe der anderen Zeichen; die
 * umgeknickte Ecke ist ein eigenes Segment. Beim Drücken knickt sie weiter ein.
 */
internal fun DrawScope.drawSheet(color: Color, press: Float = 0f) {
    val unit = size.minDimension / 48f
    fun at(x: Float, y: Float) = center + Offset(x, y) * unit
    fun shape(vararg points: Pair<Float, Float>, round: Float) = Path().apply {
        points.indices.forEach { i ->
            val (x, y) = points[i]
            val corner = at(x, y)
            fun toward(other: Pair<Float, Float>): Offset {
                val way = at(other.first, other.second) - corner
                return corner + way * (minOf(round * unit, way.getDistance() / 2) / way.getDistance())
            }
            val from = toward(points[(i + points.size - 1) % points.size])
            val to = toward(points[(i + 1) % points.size])
            if (i == 0) moveTo(from.x, from.y) else lineTo(from.x, from.y)
            quadraticTo(corner.x, corner.y, to.x, to.y)
        }
        close()
    }
    val fold = 13f + 2f * press
    val w = 16.5f
    val h = 21f
    val t = 5.5f
    // Das Blatt lässt der Ecke ihren Platz, mit derselben Lücke wie zwischen zwei Segmenten.
    val page = shape(
        -w to -h, w - fold to -h, w - fold to -h + fold, w to -h + fold, w to h, -w to h, round = 2.5f
    )
    val hole = shape(
        -w + t to -h + t, w - fold - t to -h + t, w - fold - t to -h + fold + t,
        w - t to -h + fold + t, w - t to h - t, -w + t to h - t, round = 1f
    )
    drawPath(Path.combine(PathOperation.Difference, page, hole), color)
    // Zwei kurze Zeilen, damit es auch ohne Beschriftung nach einem Dokument aussieht.
    val lines = 7f
    drawPath(shape(-lines to 1.5f, lines to 1.5f, lines to 5f, -lines to 5f, round = 1f), color)
    drawPath(shape(-lines to 8f, 2f to 8f, 2f to 11.5f, -lines to 11.5f, round = 1f), color)
    val gap = 2.5f
    drawPath(shape(w - fold + gap to -h, w to -h + fold - gap, w - fold + gap to -h + fold - gap, round = 1f), color)
}

/** Ein Bogen in den Einheiten des Zeichens: 48 auf jede Kante, Ursprung in der Mitte. */
private fun DrawScope.arc(
    color: Color, at: Offset, inner: Float, outer: Float, start: Float, sweep: Float, gap: Float = 0f
) {
    val unit = size.minDimension / 48f
    drawPath(
        segmentPath(
            center = center + at * unit, inner = inner * unit, outer = outer * unit,
            startDegrees = start, sweepDegrees = sweep, gap = gap * unit, corner = 1.2f * unit
        ),
        color
    )
}

/** @param press 0 in Ruhe, 1 gedrückt; wird nur beim Zeichnen gelesen. */
@Composable
fun ScanGlyphMark(
    glyph: ScanGlyph,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    press: () -> Float = { 0f }
) = Spacer(modifier.size(size).drawBehind { glyph.draw(this, color, press()) })
