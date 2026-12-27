// ui/components/votering/VoteRing.kt
package com.quantum_prof.vtscansuite.ui.components.votering

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.quantum_prof.vtscansuite.ui.theme.expressive
import com.quantum_prof.vtscansuite.ui.wording.words
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/** Maße aus docs/DESIGN.md. Der Durchmesser schließt herausstehende Vetos ein. */
@Immutable
data class VoteRingDimens(
    val diameter: Dp,
    val segmentLength: Dp,
    val gap: Dp,
    val corner: Dp,
    val doubtOffset: Dp,
    val vetoOffset: Dp,
    /** Mindestbreite herausstehender Stücke im Mini-Ring. */
    val minArcWidth: Dp = 0.dp
) {
    companion object {
        val Large = VoteRingDimens(216.dp, 20.dp, 2.dp, 1.5.dp, doubtOffset = 4.dp, vetoOffset = 8.dp)
        /** Zwischenstand auf dem Weg vom Mini-Ring zum großen: 0 ist mini, 1 groß. */
        fun between(fraction: Float, diameter: Dp) = VoteRingDimens(
            diameter = diameter,
            segmentLength = lerp(Mini.segmentLength, Large.segmentLength, fraction),
            gap = lerp(Mini.gap, Large.gap, fraction),
            corner = lerp(Mini.corner, Large.corner, fraction),
            doubtOffset = lerp(Mini.doubtOffset, Large.doubtOffset, fraction),
            vetoOffset = lerp(Mini.vetoOffset, Large.vetoOffset, fraction)
        )

        val Mini = VoteRingDimens(46.dp, 5.dp, 0.dp, 0.dp, doubtOffset = 2.dp, vetoOffset = 4.dp, minArcWidth = 3.dp)
    }
}

@Immutable
data class VoteRingColors(
    val clear: Color,
    val undetected: Color,
    val doubt: Color,
    val veto: Color,
    val abstained: Color,
    val open: Color
) {
    fun of(vote: Vote): Color = when (vote) {
        Vote.VETO -> veto
        Vote.DOUBT -> doubt
        Vote.CLEAR -> clear
        Vote.UNDETECTED -> undetected
        Vote.ABSTAINED -> abstained
        Vote.OPEN -> open
    }
}

object VoteRingDefaults {
    /** Wo ein Segment keine Engine ist, sondern etwa eine App. Rot und Orange kommen nur von echten Stimmen. */
    @Composable
    fun colors(
        clear: Color = MaterialTheme.colorScheme.primary,
        doubt: Color = MaterialTheme.expressive.warning,
        veto: Color = MaterialTheme.expressive.danger,
        abstained: Color = MaterialTheme.colorScheme.outline,
        open: Color = MaterialTheme.colorScheme.outline
    ) = VoteRingColors(clear, clear, doubt, veto, abstained, open)

    /** Die Stimmen der Engines. Überall dieselben Farben: Ring, Balken, Liste und Abtasten. */
    @Composable
    fun engines(
        abstained: Color = MaterialTheme.colorScheme.outline,
        open: Color = MaterialTheme.colorScheme.outline
    ) = MaterialTheme.expressive.let { VoteRingColors(it.safe, it.undetected, it.warning, it.danger, abstained, open) }
}

/** Zeitpunkt, zu dem der Ring fertig ist: ohne Animation steht er sofort. */
val RingAtRest: () -> Float = { RingTimeline.END }

/**
 * Der große Stimmenring: ein kantiges Segment pro Stimme, Vetos und Verdachtsfälle stehen
 * nach außen. So bleibt das Ergebnis auch ohne Farbe lesbar.
 *
 * Alle Maße wachsen und schrumpfen mit der tatsächlichen Größe, damit der Ring zwischen zwei
 * Ansichten wandern kann. TalkBack liest ihn samt [center] als einen einzigen Satz.
 *
 * @param time Zeit in der [RingTimeline]; wird nur beim Zeichnen gelesen.
 * @param castColor Farbe eingerasteter Stimmen, bevor das Urteil fällt.
 * @param sweepDegrees unter 360 bleibt unten eine Lücke.
 * @param growsFromMini unterwegs aus einer Liste: klein sieht er aus wie der [MiniVoteRing].
 * @param scrub Finger auf dem Ring, siehe [scrubbable].
 * @param hop ein einzelnes Segment springt kurz hoch: Der Bericht ist gemerkt. 1 = ganz oben.
 */
@Composable
fun VoteRing(
    ballots: List<Ballot>,
    modifier: Modifier = Modifier,
    diameter: Dp = VoteRingDimens.Large.diameter,
    colors: VoteRingColors = VoteRingDefaults.colors(),
    castColor: Color = colors.clear,
    time: () -> Float = RingAtRest,
    sweepDegrees: Float = 360f,
    description: String = voteRingDescription(ballots),
    growsFromMini: Boolean = false,
    scrub: RingScrub? = null,
    hop: () -> Float = { 0f },
    center: @Composable BoxScope.() -> Unit = {}
) {
    val raisedVotes = remember(ballots) { ballots.indices.filter { ballots[it].vote.isRaised } }
    Box(
        contentAlignment = Alignment.Center,
        content = {
            if (growsFromMini) Box(Modifier.scaledToRing(diameter), Alignment.Center, content = center) else center()
        },
        modifier = modifier
            .size(diameter)
            .clearAndSetSemantics {
                contentDescription = description
                scrub?.run { spokenSeats() }
            }
            .drawWithCache {
                val large = VoteRingDimens.Large
                val mini = VoteRingDimens.Mini
                val side = size.minDimension.toDp()
                val dimens = if (growsFromMini) {
                    val grown = (side - mini.diameter) / (large.diameter - mini.diameter)
                    VoteRingDimens.between(grown.coerceIn(0f, 1f), side)
                } else large
                val unit = size.minDimension / dimens.diameter.value
                val outer = size.minDimension / 2f - dimens.vetoOffset.value * unit
                val length = dimens.segmentLength.value * unit
                val hairline = maxOf(unit, 0.75.dp.toPx())
                val pitch = sweepDegrees / ballots.size.coerceAtLeast(1)
                val first = (360f - sweepDegrees) / 2f + if (sweepDegrees < 360f) 180f else 0f
                // Auch der Umriss einer Enthaltung verrät das Urteil nicht vorab.
                val castOutline = if (castColor == colors.clear) colors.abstained else castColor
                val ranks = raisedVotes.withIndex().associate { (rank, seat) -> seat to rank }

                fun path(
                    index: Int, offset: Float, inset: Float = 0f, size: Float = 1f, gap: Float = 1f,
                    grow: Float = 0f, wide: Float = 0f
                ) =
                    segmentPath(
                        center = this.size.center(),
                        inner = outer - length * (1f + size) / 2 + offset + inset,
                        outer = outer - length * (1f - size) / 2 + offset - inset + grow,
                        startDegrees = first + index * pitch - wide / 2,
                        sweepDegrees = pitch + wide,
                        gap = dimens.gap.value * unit * gap + 2 * inset,
                        corner = dimens.corner.value * unit * gap
                    )
                // Klein bleibt ein Einwand mindestens so breit wie im Mini-Ring, sonst verschwände er unterwegs.
                val widen = if (growsFromMini && dimens.gap < large.gap) {
                    val least = degrees(mini.minArcWidth.toPx() / outer)
                    (least - pitch).coerceAtLeast(0f) * (1f - dimens.gap / large.gap)
                } else 0f
                fun offsetOf(vote: Vote) = when (vote) {
                    Vote.VETO -> dimens.vetoOffset.value * unit
                    Vote.DOUBT -> dimens.doubtOffset.value * unit
                    else -> 0f
                }
                fun DrawScope.dot(index: Int, alpha: Float = 1f) = drawCircle(
                    colors.open, 1.5f * unit, alpha = alpha,
                    center = size.center() + polar(outer - length / 2, first + (index + 0.5f) * pitch)
                )

                // Kontur nach innen, damit sie nicht breiter wirkt als eine Stimme.
                val seats = ballots.mapIndexed { i, ballot ->
                    path(
                        i, offsetOf(ballot.vote),
                        inset = if (ballot.vote == Vote.ABSTAINED) hairline / 2 else 0f,
                        wide = if (ballot.vote.isRaised) widen else 0f
                    )
                }
                // Der ruhende Ring: je Stimme ein Pfad, einmal berechnet.
                val resting = listOf(Vote.ABSTAINED, Vote.UNDETECTED, Vote.CLEAR, Vote.DOUBT, Vote.VETO).associateWith { vote ->
                    Path().apply { seats.forEachIndexed { i, seat -> if (ballots[i].vote == vote) addPath(seat) } }
                }

                onDrawBehind {
                    val now = time()
                    val grip = scrub?.grip ?: 0f
                    val jump = hop()
                    if (now >= RingTimeline.END && (grip > 0f || jump > 0f)) {
                        // Die Segmente unter dem Finger wachsen nach außen, der Rest bleibt liegen.
                        ballots.forEachIndexed { i, ballot ->
                            val vote = ballot.vote
                            if (vote == Vote.OPEN) return@forEachIndexed dot(i)
                            val touch = if (grip > 0f) scrub?.lift(i) ?: 0f else 0f
                            val lift = touch * RingScrub.LIFT * unit
                            // Derselbe Platz wie im Zeichen für „Saved“: rechts oben.
                            val up = if (i == ballots.size / 8) jump * HOP * unit else 0f
                            val line = if (vote == Vote.ABSTAINED) hairline / 2 else 0f
                            val shape = if (lift > 0f || up != 0f) path(i, offsetOf(vote) + up, line, grow = lift) else seats[i]
                            if (vote == Vote.ABSTAINED) drawPath(shape, colors.abstained, style = Stroke(hairline))
                            else {
                                val color = colors.of(vote)
                                drawPath(shape, color.copy(alpha = color.alpha + (1f - color.alpha) * 0.7f * touch))
                            }
                        }
                        return@onDrawBehind
                    }
                    if (now >= RingTimeline.END) {
                        resting.forEach { (vote, path) ->
                            if (vote == Vote.ABSTAINED) drawPath(path, colors.abstained, style = Stroke(hairline))
                            else drawPath(path, colors.of(vote))
                        }
                        ballots.forEachIndexed { i, ballot -> if (ballot.vote == Vote.OPEN) dot(i) }
                        return@onDrawBehind
                    }

                    val verdict = RingTimeline.verdict(now)
                    val closing = if (raisedVotes.isEmpty()) RingTimeline.closing(now) else 0f
                    ballots.forEachIndexed { i, ballot ->
                        val vote = ballot.vote
                        val seated = if (vote == Vote.OPEN) 0f else RingTimeline.seated(i, ballots.size, now)
                        if (seated < 1f) dot(i, 1f - seated)
                        if (seated == 0f) return@forEachIndexed
                        // Stimmen kommen von innen: nach außen geht es nur mit einem Einwand.
                        val slide = -10f * unit * (1f - seated)
                        val grown = 0.4f + 0.6f * seated
                        if (vote == Vote.ABSTAINED) {
                            drawPath(
                                path(i, slide, hairline / 2, grown),
                                lerp(castOutline, colors.abstained, verdict), seated, Stroke(hairline)
                            )
                        } else {
                            val raise = ranks[i]?.let { RingTimeline.raised(it, raisedVotes.size, now) } ?: verdict
                            drawPath(
                                path(i, slide + offsetOf(vote) * raise, size = grown, gap = 1f - closing),
                                lerp(castColor, colors.of(vote), raise.coerceIn(0f, 1f)),
                                alpha = seated
                            )
                        }
                    }
                }
            }
    )
}

/** Unterwegs wächst die Mitte mit dem Ring und erscheint erst, wenn sie hineinpasst. */
private fun Modifier.scaledToRing(diameter: Dp) = layout { measurable, constraints ->
    val full = diameter.roundToPx()
    val scale = (minOf(constraints.maxWidth, constraints.maxHeight) / full.toFloat()).coerceAtMost(1f)
    val content = measurable.measure(Constraints(maxWidth = full, maxHeight = full))
    layout(content.width, content.height) {
        content.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            alpha = ((scale - 0.4f) / 0.5f).coerceIn(0f, 1f)
        }
    }
}

/**
 * Die Antwort in der Mitte: erste Zeile groß, zweite klein. Wächst mit der Schriftgröße,
 * aber nie über den Ring hinaus.
 */
@Composable
fun RingAnswer(answer: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier.width(124.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        RingLine(answer.substringBefore('\n'), 52.sp, 60.dp, FontWeight.Black, color)
        RingLine(answer.substringAfter('\n'), 20.sp, 28.dp, FontWeight.Bold, color)
    }
}

@Composable
private fun RingLine(text: String, size: TextUnit, limit: Dp, weight: FontWeight, color: Color) {
    val max = with(LocalDensity.current) { minOf(size.toPx(), limit.toPx()).toSp() }
    BasicText(
        text = text,
        maxLines = 1,
        softWrap = false,
        style = MaterialTheme.typography.displayMedium.copy(
            color = color,
            fontWeight = weight,
            lineHeight = TextUnit.Unspecified,
            textAlign = TextAlign.Center
        ),
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = max, stepSize = 0.5.sp)
    )
}

/** So hoch springt das Segment beim Speichern, in Einheiten des Rings. */
private const val HOP = 7f

private const val MINI_DOTS = 20

/** So weit tritt der Bogen zurück, wenn etwas heraussteht. */
internal const val MINI_FADED = 0.45f

/**
 * Der Ring für Listen: ein durchgehender Bogen, aus dem nur Vetos und Verdachtsfälle
 * herausstehen. Einzelne Engines wären in dieser Größe nicht mehr zu erkennen.
 */
@Composable
fun MiniVoteRing(
    ballots: List<Ballot>,
    modifier: Modifier = Modifier,
    colors: VoteRingColors = VoteRingDefaults.engines(),
    description: String = voteRingDescription(ballots),
    /** Beim Löschen: Der Ring geht unten auf und verblasst. 1 = weg. */
    opening: () -> Float = { 0f }
) {
    val dimens = VoteRingDimens.Mini
    val votes = remember(ballots) { ballots.map { it.vote } }
    val tally = remember(votes) { tallyOf(votes) }
    Box(
        modifier
            .size(dimens.diameter)
            .clearAndSetSemantics { if (description.isNotEmpty()) contentDescription = description }
            .drawWithCache {
                val outer = size.minDimension / 2f - dimens.vetoOffset.toPx()
                val length = dimens.segmentLength.toPx()
                val minSweep = degrees(dimens.minArcWidth.toPx() / outer)
                val arcs = miniArcs(votes, minSweep).map { arc ->
                    val offset = if (arc.vote == Vote.VETO) dimens.vetoOffset else dimens.doubtOffset
                    arc.vote to segmentPath(
                        size.center(), outer - length, outer + offset.toPx(),
                        arc.start, arc.sweep, gap = 0f, corner = 0f
                    )
                }
                val hairline = 1.dp.toPx()
                // Der Bogen steht für alle zusammen: Er hat die Farbe der meisten Stimmen ohne Einwand.
                val clear = if (votes.count { it == Vote.CLEAR } * 2 >= tally.clear) colors.clear else colors.undetected
                // Steht etwas heraus, tritt er zurück, damit es sofort auffällt.
                val base = if (arcs.isEmpty()) clear else clear.copy(alpha = clear.alpha * MINI_FADED)
                onDrawBehind {
                    val open = opening()
                    // Ohne Stimmen gibt es keinen Bogen, der sich öffnen könnte; er verblasst nur.
                    val fade = 1f - open
                    if (open > 0f && tally.total > 0) {
                        val middle = outer - length / 2
                        val gap = 200f * open
                        drawArc(
                            base, 90f + gap / 2, 360f - gap, useCenter = false,
                            topLeft = size.center() - Offset(middle, middle), size = Size(2 * middle, 2 * middle),
                            alpha = fade, style = Stroke(length)
                        )
                        arcs.forEach { (vote, path) ->
                            drawPath(path, if (vote == Vote.VETO) colors.veto else colors.doubt, alpha = fade)
                        }
                        return@onDrawBehind
                    }
                    if (tally.total > 0) {
                        drawCircle(base, outer - length / 2, style = Stroke(length))
                    } else if (votes.any { it == Vote.OPEN }) {
                        // Noch nicht gefragt: blasse Punkte wie im großen Ring, nur weniger.
                        repeat(MINI_DOTS) {
                            drawCircle(
                                colors.open, 1.dp.toPx(),
                                size.center() + polar(outer - length / 2, it * 360f / MINI_DOTS),
                                alpha = fade
                            )
                        }
                    } else {
                        // Niemand hat geurteilt: nur die Umrisse, damit nichts nach Freispruch aussieht.
                        drawCircle(colors.abstained, outer - hairline / 2, alpha = fade, style = Stroke(hairline))
                        drawCircle(colors.abstained, outer - length + hairline / 2, alpha = fade, style = Stroke(hairline))
                    }
                    arcs.forEach { (vote, path) ->
                        drawPath(path, if (vote == Vote.VETO) colors.veto else colors.doubt)
                    }
                }
            }
    )
}

/** Der ruhende große Ring ohne Komposition, für das Widget. */
internal fun DrawScope.drawVotes(ballots: List<Ballot>, colors: VoteRingColors) {
    val dimens = VoteRingDimens.Large
    val unit = size.minDimension / dimens.diameter.value
    val outer = size.minDimension / 2f - dimens.vetoOffset.value * unit
    val length = dimens.segmentLength.value * unit
    val hairline = maxOf(unit, 0.75.dp.toPx())
    val pitch = 360f / ballots.size.coerceAtLeast(1)
    ballots.forEachIndexed { i, (_, vote) ->
        if (vote == Vote.OPEN) {
            drawCircle(colors.open, 2f * unit, size.center() + polar(outer - length / 2, (i + 0.5f) * pitch))
            return@forEachIndexed
        }
        val offset = when (vote) {
            Vote.VETO -> dimens.vetoOffset.value * unit
            Vote.DOUBT -> dimens.doubtOffset.value * unit
            else -> 0f
        }
        val inset = if (vote == Vote.ABSTAINED) hairline / 2 else 0f
        val path = segmentPath(
            size.center(), outer - length + offset + inset, outer + offset - inset, i * pitch, pitch,
            gap = dimens.gap.value * unit + 2 * inset, corner = dimens.corner.value * unit
        )
        if (vote == Vote.ABSTAINED) drawPath(path, colors.abstained, style = Stroke(hairline))
        else drawPath(path, colors.of(vote))
    }
}

/** „67 engines, 3 vetoes, 5 abstained.“ */
@Composable
internal fun voteRingDescription(ballots: List<Ballot>): String {
    val words = words()
    return remember(ballots, words) { words.spokenRing(tallyOf(ballots.map { it.vote })) }
}

// ---- Geometrie ----

internal fun Size.center() = Offset(width / 2f, height / 2f)

private fun degrees(radians: Float) = radians * 180f / PI.toFloat()

/** Grad im Uhrzeigersinn ab 12 Uhr. */
internal fun polar(radius: Float, degrees: Float): Offset {
    val rad = (degrees - 90f) * PI.toFloat() / 180f
    return Offset(radius * cos(rad), radius * sin(rad))
}

/**
 * Ein Ringsegment, dessen Lücke zum Nachbarn innen und außen gleich breit ist. Wird es bei
 * vielen Engines eng, schrumpft die Lücke, damit vom Segment immer etwas übrig bleibt.
 */
internal fun segmentPath(
    center: Offset,
    inner: Float,
    outer: Float,
    startDegrees: Float,
    sweepDegrees: Float,
    gap: Float,
    corner: Float
): Path = Path().apply {
    val outerRect = Rect(center, outer)
    val innerRect = Rect(center, inner)
    if (sweepDegrees >= 360f && gap == 0f) {
        addOval(outerRect)
        addOval(innerRect)
        fillType = PathFillType.EvenOdd
        return@apply
    }
    val halfSweep = sweepDegrees / 2f
    val mid = startDegrees + halfSweep
    val innerWidth = inner * sweepDegrees * PI.toFloat() / 180f
    val halfGap = minOf(gap, innerWidth * 0.4f) / 2f
    val c = minOf(corner, (innerWidth - 2 * halfGap) / 3f, (outer - inner) / 3f)

    // Halber Öffnungswinkel im Abstand r, wenn die Kante um extra von der Mitte wegrückt.
    fun half(r: Float, extra: Float = 0f) =
        halfSweep - degrees(asin(((halfGap + extra) / r).coerceIn(0f, 1f)))
    fun at(r: Float, angle: Float) = center + polar(r, angle)

    val outerArc = half(outer, c)
    val innerArc = half(inner, c)
    fun moveCorner(corner: Offset, to: Offset) = quadraticTo(corner.x, corner.y, to.x, to.y)

    at(outer, mid - outerArc).let { moveTo(it.x, it.y) }
    arcTo(outerRect, mid - outerArc - 90f, 2 * outerArc, forceMoveTo = false)
    moveCorner(at(outer, mid + half(outer)), at(outer - c, mid + half(outer - c)))
    at(inner + c, mid + half(inner + c)).let { lineTo(it.x, it.y) }
    moveCorner(at(inner, mid + half(inner)), at(inner, mid + innerArc))
    arcTo(innerRect, mid + innerArc - 90f, -2 * innerArc, forceMoveTo = false)
    moveCorner(at(inner, mid - half(inner)), at(inner + c, mid - half(inner + c)))
    at(outer - c, mid - half(outer - c)).let { lineTo(it.x, it.y) }
    moveCorner(at(outer, mid - half(outer)), at(outer, mid - outerArc))
    close()
}
