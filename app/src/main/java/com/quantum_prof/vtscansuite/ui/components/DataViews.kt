// ui/components/DataViews.kt
package com.quantum_prof.vtscansuite.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.ui.theme.expressive
import kotlin.math.log10

// Kleine Bilder für Zahlen im ausführlichen Bericht, aus denselben Segmenten wie der Ring.
// Mengen tragen nur eine Farbe: Rot und Grün gehören den Stimmen. Jeder Wert steht auch als
// Text da, deshalb sind die Zeichnungen für TalkBack stumm.

/** Ein Halt auf einer Strecke. [gap] steht zwischen ihm und dem vorigen, etwa „38 days later“. */
data class Stop(val title: String, val text: String, val gap: String? = null, val gapHeight: Dp = 0.dp)

/** Eine Strecke von oben nach unten: Zeitpunkte oder Weiterleitungen. Der letzte Halt ist gefüllt. */
@Composable
fun Route(stops: List<Stop>) = Column {
    val accent = MaterialTheme.colorScheme.primary
    val quiet = MaterialTheme.colorScheme.outlineVariant
    stops.forEachIndexed { i, stop ->
        if (i > 0) Row(Modifier.height(IntrinsicSize.Min).heightIn(min = maxOf(14.dp, stop.gapHeight)), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.width(14.dp).fillMaxHeight().heightIn(min = maxOf(14.dp, stop.gapHeight))) {
                drawLine(quiet, Offset(center.x, 0f), Offset(center.x, size.height), 2.dp.toPx())
            }
            stop.gap?.let {
                Text(
                    it, Modifier.padding(start = 14.dp),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(Modifier.height(IntrinsicSize.Min).semantics(mergeDescendants = true) {}) {
            Canvas(Modifier.width(14.dp).fillMaxHeight()) {
                val dot = Offset(center.x, 10.dp.toPx())
                val r = 5.dp.toPx()
                if (i > 0) drawLine(quiet, Offset(center.x, 0f), dot.copy(y = dot.y - r), 2.dp.toPx())
                if (i < stops.lastIndex) drawLine(quiet, dot.copy(y = dot.y + r), Offset(center.x, size.height), 2.dp.toPx())
                if (i == stops.lastIndex) drawCircle(accent, r + 1.dp.toPx(), dot)
                else drawCircle(accent, r, dot, style = Stroke(2.dp.toPx()))
            }
            Column(Modifier.padding(start = 14.dp)) {
                Text(stop.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(stop.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Längere Pausen bekommen mehr Platz, aber nur so viel, dass Jahre nicht die Seite füllen. */
fun gapHeight(days: Long): Dp = (18 + 9 * log10(days.coerceAtLeast(0) + 1f)).dp

data class Share(val label: String, val value: String, val fraction: Float)

/** Wie viel wovon, das Größte zuerst. */
@Composable
fun ShareBars(shares: List<Share>) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    shares.sortedByDescending { it.fraction }.forEach { share ->
        Column(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(5.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(share.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(share.value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                bar(track, 0f, size.width)
                bar(accent, 0f, (size.width * share.fraction.coerceIn(0f, 1f)).coerceAtLeast(4.dp.toPx()))
            }
        }
    }
}

/** Zwei Seiten einer Waage: Beide wachsen aus der Mitte, die längere überwiegt. */
@Composable
fun Balance(left: Int, right: Int, leftText: String, rightText: String) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    val good = MaterialTheme.expressive.undetected
    val bad = MaterialTheme.expressive.danger
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val middle = MaterialTheme.colorScheme.outline
    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
        val half = size.width / 2
        val gap = 3.dp.toPx()
        val most = maxOf(left, right, 1).toFloat()
        val top = 4.dp.toPx()
        val h = 8.dp.toPx()
        bar(track, 0f, half - gap, top, h)
        bar(track, half + gap, half - gap, top, h)
        val l = (half - gap) * left / most
        val r = (half - gap) * right / most
        if (left > 0) bar(good, half - gap - l, l, top, h)
        if (right > 0) bar(bad, half + gap, r, top, h)
        drawLine(middle, Offset(half, 0f), Offset(half, size.height), 2.dp.toPx())
    }
    Row {
        Text(leftText, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(rightText, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
    }
}

/** Einzelne Zahlen, groß und nebeneinander. */
@Composable
fun NumberTiles(numbers: List<Pair<String, String>>) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    numbers.chunked(3).forEach { line ->
        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) {
            line.forEach { (label, value) ->
                Surface(
                    Modifier.weight(1f).fillMaxHeight().semantics(mergeDescendants = true) {},
                    MaterialTheme.shapes.small, MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            // Eine angefangene Reihe behält die Breite der anderen.
            if (numbers.size > 3) repeat(3 - line.size) { Box(Modifier.weight(1f)) }
        }
    }
}

/** Ein Segment je Android-Version: gefüllt, wo die App läuft, herausstehend, wofür sie gebaut ist. */
@Composable
fun VersionStrip(min: Int, target: Int) {
    val accent = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.surfaceContainerHighest
    val levels = minOf(OLDEST_SHOWN, min)..maxOf(NEWEST_KNOWN, target)
    Canvas(Modifier.fillMaxWidth().height(24.dp)) {
        val gap = 3.dp.toPx()
        val wide = (size.width - gap * (levels.count() - 1)) / levels.count()
        levels.forEachIndexed { i, level ->
            val top = if (level == target) 0f else 7.dp.toPx()
            bar(if (level >= min) accent else off, i * (wide + gap), wide, top, size.height - top)
        }
    }
}

private const val OLDEST_SHOWN = 21
private const val NEWEST_KNOWN = 36

/** „30“ → „11“. Unbekannte Stufen bleiben ohne Namen. */
fun androidVersion(api: Int): String? = when (api) {
    21 -> "5.0"
    22 -> "5.1"
    23 -> "6"
    24 -> "7.0"
    25 -> "7.1"
    26 -> "8.0"
    27 -> "8.1"
    in 28..31 -> "${api - 19}"
    32 -> "12L"
    in 33..36 -> "${api - 20}"
    else -> null
}

/** Ein Platz unter einer Million, von links (Platz 1) nach rechts. Jeder Strich ist das Zehnfache. */
@Composable
fun RankTrack(rank: Int) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
        val r = 6.dp.toPx()
        val long = size.width - 2 * r
        drawLine(track, Offset(r, center.y), Offset(size.width - r, center.y), 2.dp.toPx())
        for (step in 0..6) (r + long * step / 6).let {
            drawLine(track, Offset(it, center.y - 4.dp.toPx()), Offset(it, center.y + 4.dp.toPx()), 2.dp.toPx())
        }
        drawCircle(accent, r, Offset(r + long * rankShare(rank), center.y))
    }
}

internal fun rankShare(rank: Int): Float = (log10(rank.coerceAtLeast(1).toFloat()) / 6f).coerceIn(0f, 1f)

/** Ein Muster aus dem Hash: gleiche Datei, gleiches Muster. Zum Wiedererkennen, nicht zum Prüfen. */
@Composable
fun HashPattern(hash: String) {
    val bytes = hashBytes(hash)
    if (bytes.isEmpty()) return
    val accent = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth().height(40.dp)) {
        val gap = 3.dp.toPx()
        val wide = (size.width - gap * (bytes.size - 1)) / bytes.size
        bytes.forEachIndexed { i, byte ->
            val high = size.height * (0.12f + 0.88f * byte / 255f)
            bar(accent, i * (wide + gap), wide, (size.height - high) / 2, high)
        }
    }
}

internal fun hashBytes(hash: String): List<Int> = hash.chunked(2).map { it.toIntOrNull(16) ?: return emptyList() }

private fun DrawScope.bar(color: Color, left: Float, width: Float, top: Float = 0f, height: Float = size.height) =
    drawRoundRect(color, Offset(left, top), Size(width, height), CornerRadius(2.dp.toPx()))
