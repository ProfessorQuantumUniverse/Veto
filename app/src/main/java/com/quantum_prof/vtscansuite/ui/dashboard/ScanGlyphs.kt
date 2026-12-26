// ui/dashboard/ScanGlyphs.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.ui.components.votering.segmentPath

/**
 * Die Zeichen der vier Wege, alle aus Stücken des Stimmenrings. Beim Drücken tut jedes, wofür
 * es steht: Die Glieder greifen ineinander, die Datei fällt in den Ring, die Apps rücken
 * auseinander, das gemerkte Ergebnis springt hoch.
 */
enum class ScanGlyph(internal val draw: DrawScope.(Color, Float) -> Unit) {
    Link({ color, press ->
        val reach = 9.5f - 2.5f * press
        arc(color, Offset(-reach, 0f), 8f, 14f, start = 45f + 60f, sweep = 270f)
        arc(color, Offset(reach, 0f), 8f, 14f, start = 285f, sweep = 270f)
    }),
    File({ color, press ->
        arc(color, Offset(0f, 3f), 11f, 18f, start = 40f, sweep = 280f)
        // Ein Stimmzettel, der von oben in den offenen Ring fällt.
        val unit = size.minDimension / 48f
        drawRoundRect(
            color,
            topLeft = center + Offset(-5f, -22f + 13f * press) * unit,
            size = Size(10f, 14f) * unit,
            cornerRadius = CornerRadius(1.2f * unit)
        )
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
