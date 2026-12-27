// share/ShareCard.kt
package com.quantum_prof.vtscansuite.share

import android.content.Context
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.ui.components.drawShield
import com.quantum_prof.vtscansuite.ui.components.votering.Ballot
import com.quantum_prof.vtscansuite.ui.components.votering.VoteRingColors
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
import com.quantum_prof.vtscansuite.ui.components.votering.drawVotes
import com.quantum_prof.vtscansuite.ui.components.votering.toTally
import com.quantum_prof.vtscansuite.ui.theme.DangerDark
import com.quantum_prof.vtscansuite.ui.theme.PrimaryDark
import com.quantum_prof.vtscansuite.ui.theme.WarningDark
import com.quantum_prof.vtscansuite.ui.util.formatDay
import com.quantum_prof.vtscansuite.ui.wording.VerdictText
import com.quantum_prof.vtscansuite.ui.wording.Words

/** Alles, was auf dem Teilen-Bild steht. */
data class ShareCard(
    val ballots: List<Ballot>,
    val verdict: VerdictText,
    val footer: String,
    val target: ShareTarget?
)

fun shareCardOf(report: FileReportResponse, words: Words, target: ShareTarget?): ShareCard {
    val attr = report.data.attributes
    val tally = attr.lastAnalysisStats.toTally()
    val day = formatDay(attr.lastAnalysisDate)
    return ShareCard(
        ballots = ballotsOf(attr.lastAnalysisResults.values, attr.lastAnalysisStats),
        verdict = words.verdict(tally),
        footer = listOfNotNull(words.overviewText(tally.total).takeIf { tally.total > 0 }, day).joinToString(" · "),
        target = target
    )
}

const val SHARE_WIDTH = 1080
const val SHARE_HEIGHT = 1350

// Immer dieselben Farben, unabhängig vom Design des Telefons.
private val Ground = Color(0xFF17163F)
private val Raised = Color(0xFF24235A)
private val Bright = Color(0xFFF0EEFF)
private val Quiet = Color(0xFFBDBBE2)

/**
 * Zeichnet das Bild auf dem Gerät. Schriftgröße und Auflösung des Telefons spielen keine Rolle:
 * Es sieht überall gleich aus. Darf im Hintergrund laufen.
 */
fun renderShareCard(context: Context, card: ShareCard): ImageBitmap {
    val image = ImageBitmap(SHARE_WIDTH, SHARE_HEIGHT)
    val density = Density(3f, 1f)
    val text = TextMeasurer(createFontFamilyResolver(context.applicationContext), density, LayoutDirection.Ltr)
    CanvasDrawScope().draw(
        density, LayoutDirection.Ltr, Canvas(image), Size(SHARE_WIDTH.toFloat(), SHARE_HEIGHT.toFloat())
    ) { drawShareCard(card, text) }
    return image
}

private fun DrawScope.drawShareCard(card: ShareCard, measurer: TextMeasurer) {
    val margin = 26.dp.toPx()
    val width = size.width - 2 * margin
    fun lay(
        text: String, size: TextUnit, color: Color, weight: FontWeight = FontWeight.Normal, lines: Int = 2,
        overflow: TextOverflow = TextOverflow.Ellipsis, maxWidth: Float = width
    ) = measurer.measure(
        text,
        TextStyle(color, size, weight, textAlign = TextAlign.Center, lineHeight = size * 1.28f),
        overflow, maxLines = lines, constraints = Constraints(maxWidth = maxWidth.toInt())
    )
    fun centered(text: TextLayoutResult, top: Float) =
        drawText(text, topLeft = Offset((size.width - text.size.width) / 2f, top))

    drawRect(Ground)

    // Kopf: Schild und Name.
    val mark = 26.dp.toPx()
    val title = lay("Veto", 21.sp, Bright, FontWeight.Black, lines = 1)
    inset(margin, margin, size.width - margin - mark, size.height - margin - mark) { drawShield(PrimaryDark) }
    drawText(title, topLeft = Offset(margin + mark + 6.dp.toPx(), margin + (mark - title.size.height) / 2f))

    // Von unten nach oben: Der Ring bekommt, was die Texte übrig lassen.
    val footer = lay(card.footer, 13.sp, Quiet, lines = 1)
    var bottom = size.height - margin - footer.size.height
    centered(footer, bottom)
    bottom -= 14.dp.toPx()

    card.target?.let { target ->
        val pad = 12.dp.toPx()
        val name = lay(
            target.text, 14.sp, Bright, FontWeight.Medium,
            // Bei Dateien zählt auch die Endung, bei Adressen der Anfang.
            lines = if (target.isLink) 2 else 1,
            overflow = if (target.isLink) TextOverflow.Ellipsis else TextOverflow.MiddleEllipsis,
            maxWidth = width - 2 * pad
        )
        val height = name.size.height + 1.4f * pad
        bottom -= height
        drawRoundRect(
            Raised, Offset(margin, bottom), Size(width, height), CornerRadius(14.dp.toPx())
        )
        centered(name, bottom + 0.7f * pad)
        bottom -= 16.dp.toPx()
    }

    card.verdict.detail?.let {
        val detail = lay(it, 14.5.sp, Quiet, lines = 3)
        bottom -= detail.size.height
        centered(detail, bottom)
        bottom -= 5.dp.toPx()
    }
    val headline = lay(card.verdict.headline, 22.sp, Bright, FontWeight.Bold, lines = 3)
    bottom -= headline.size.height
    centered(headline, bottom)
    bottom -= 14.dp.toPx()

    val top = margin + mark + 8.dp.toPx()
    val side = minOf(bottom - top, 250.dp.toPx())
    val left = (size.width - side) / 2f
    val ringTop = top + (bottom - top - side) / 2f
    val hasRaised = card.ballots.any { it.vote.isRaised }
    inset(left, ringTop, left, size.height - ringTop - side) {
        drawVotes(
            card.ballots,
            VoteRingColors(
                clear = if (hasRaised) PrimaryDark.copy(alpha = 0.4f) else PrimaryDark,
                undetected = if (hasRaised) PrimaryDark.copy(alpha = 0.4f) else PrimaryDark,
                doubt = WarningDark, veto = DangerDark, abstained = Quiet.copy(alpha = 0.7f), open = Quiet
            )
        )
    }

    // Die Antwort füllt die Mitte, höchstens so weit wie im Bericht.
    fun fitted(text: String, part: Float, weight: FontWeight): TextLayoutResult {
        var px = side * part
        var laid = lay(text, px.toSp(), Bright, weight, lines = 1, maxWidth = side)
        while (laid.size.width > side * 0.6f && px > side * 0.04f) {
            px *= 0.94f
            laid = lay(text, px.toSp(), Bright, weight, lines = 1, maxWidth = side)
        }
        return laid
    }
    val big = fitted(card.verdict.answer.substringBefore('\n'), 0.25f, FontWeight.Black)
    val small = fitted(card.verdict.answer.substringAfter('\n'), 0.095f, FontWeight.Bold)
    val answerTop = ringTop + (side - big.size.height - small.size.height) / 2f
    centered(big, answerTop)
    centered(small, answerTop + big.size.height)
}
