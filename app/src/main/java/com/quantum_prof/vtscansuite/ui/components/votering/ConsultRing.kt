// ui/components/votering/ConsultRing.kt
package com.quantum_prof.vtscansuite.ui.components.votering

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlin.math.PI
import kotlin.math.sin

/**
 * Was der Ring zeigt, solange es kein Urteil gibt. Nie Stimmen: Alle Segmente sind gleich und
 * neutral, und jede Bewegung steht für etwas, das gerade wirklich läuft.
 */
enum class RingScene {
    /** Nachschlagen: blasse Punkte, ein Licht läuft herum. */
    LOOKUP,

    /** Senden: Der Ring füllt sich mit dem echten Fortschritt. */
    UPLOAD,

    /** Warten auf die Engines: Die Segmente heben und senken sich. */
    WAIT,

    /** Nichts läuft: nur die Punkte. So beginnt auch das Urteil. */
    STILL,

    /** Upload-Frage: Der Ring steht unten offen. */
    QUESTION,

    /** Zu viele Anfragen: vier Blöcke für vier Anfragen pro Minute. */
    RECESS
}

/** Ein Augenblick der Beratung; alle Werte 0..1, [clock] in Millisekunden. */
data class ConsultLook(
    val light: Float = 0f,
    /** Wie weit die Segmente aus den Punkten gewachsen sind. */
    val body: Float = 0f,
    val filled: Float = 1f,
    val breath: Float = 0f,
    val opening: Float = 0f,
    val blocks: Float = 0f,
    /** Wie viel der Wartezeit vorbei ist. */
    val waited: Float = 0f,
    val clock: Float = 0f
)

object ConsultTimeline {
    /** Eine Runde des Lichts. */
    const val LAP = 2_000f
    private const val BREATH = 2_800f
    private const val TRAIL = 0.22f

    /** Helligkeit eines Platzes: voll am Licht, dahinter ein kurzer Schweif. */
    fun light(index: Int, count: Int, clock: Float): Float {
        val behind = ((clock / LAP - index / count.toFloat()) % 1f + 1f) % 1f
        return (1f - behind / TRAIL).coerceAtLeast(0f)
    }

    /** Wie weit ein Segment gerade gehoben ist. Drei Wellen wandern langsam herum. */
    fun breath(index: Int, count: Int, clock: Float): Float =
        0.5f + 0.5f * sin(2 * PI.toFloat() * (clock / BREATH - 3f * index / count))
}

/**
 * Der Ring der Beratung. Zwischen zwei Szenen läuft jeder Wert für sich weiter, damit auch ein
 * schneller Wechsel nie springt.
 *
 * @param progress echter Fortschritt beim [RingScene.UPLOAD].
 * @param waited vergangener Anteil der Wartezeit bei [RingScene.RECESS].
 */
@Composable
fun ConsultRing(
    scene: RingScene,
    modifier: Modifier = Modifier,
    progress: Float = 0f,
    waited: Float = 0f,
    center: @Composable BoxScope.() -> Unit = {}
) {
    @Composable
    fun part(on: Boolean, millis: Int = 350) =
        animateFloatAsState(if (on) 1f else 0f, tween(millis), label = "consult")

    val light by part(scene == RingScene.LOOKUP, 220)
    val body by part(scene == RingScene.UPLOAD || scene == RingScene.WAIT)
    val breath by part(scene == RingScene.WAIT, 600)
    val opening by part(scene == RingScene.QUESTION)
    val blocks by part(scene == RingScene.RECESS)
    val waitedNow by animateFloatAsState(waited, tween(300), label = "waited")

    val filled = remember { Animatable(1f) }
    LaunchedEffect(scene, progress) {
        when {
            // Beginnt das Senden, ist noch nichts gefüllt; das soll nicht wie Leerlaufen aussehen.
            scene == RingScene.UPLOAD && body < 0.05f -> filled.snapTo(progress)
            scene == RingScene.UPLOAD -> filled.animateTo(progress, tween(200))
            scene == RingScene.WAIT && body < 0.05f -> filled.snapTo(1f)
            scene == RingScene.WAIT -> filled.animateTo(1f, tween(200))
        }
    }

    // Die Uhr läuft nur, solange sich etwas bewegt.
    val clock = remember { mutableFloatStateOf(0f) }
    val still = remember { !ValueAnimator.areAnimatorsEnabled() }
    val moves = !still && (scene == RingScene.LOOKUP || scene == RingScene.WAIT || light > 0f || breath > 0f)
    LaunchedEffect(moves) {
        if (!moves) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            clock.floatValue += (now - last) / 1_000_000f
            last = now
        }
    }

    ConsultRing(
        look = {
            ConsultLook(
                light = if (still) 0f else light, body = body, filled = filled.value,
                breath = if (still) 0f else breath, opening = opening, blocks = blocks,
                waited = waitedNow, clock = clock.floatValue
            )
        },
        modifier = modifier,
        center = center
    )
}

/** @param look wird nur beim Zeichnen gelesen. */
@Composable
fun ConsultRing(
    look: () -> ConsultLook,
    modifier: Modifier = Modifier,
    center: @Composable BoxScope.() -> Unit = {}
) {
    val neutral = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    Box(
        contentAlignment = Alignment.Center,
        content = center,
        modifier = modifier
            .size(VoteRingDimens.Large.diameter)
            // Den Stand sagt der Text darunter.
            .clearAndSetSemantics {}
            .drawBehind { drawConsult(look(), neutral, accent) }
    )
}

private fun DrawScope.drawConsult(look: ConsultLook, neutral: Color, accent: Color) {
    val dimens = VoteRingDimens.Large
    val unit = size.minDimension / dimens.diameter.value
    val outer = size.minDimension / 2f - dimens.vetoOffset.value * unit
    val length = dimens.segmentLength.value * unit
    val middle = outer - length / 2

    if (look.blocks < 1f) {
        // Die Lücke öffnet sich unten, die Plätze rücken nach oben zusammen.
        val squeeze = 1f - look.opening * OPENING / 360f
        val pitch = 360f / OPEN_SEATS
        val shown = 1f - look.blocks
        repeat(OPEN_SEATS) { i ->
            val angle = (i + 0.5f) * pitch
            val mid = (if (angle <= 180f) angle else angle - 360f) * squeeze
            val fill = (look.filled * OPEN_SEATS - i).coerceIn(0f, 1f)
            val grown = look.body * fill
            if (grown < 1f) {
                val glow = ConsultTimeline.light(i, OPEN_SEATS, look.clock) * look.light
                val at = size.center() + polar(middle, mid)
                drawCircle(neutral.copy(alpha = 0.45f), 1.5f * unit, at, (1f - grown) * shown)
                if (glow > 0f) drawCircle(accent, (1.5f + 2.5f * glow) * unit, at, glow * shown)
            }
            if (grown > 0f) {
                val lift = ConsultTimeline.breath(i, OPEN_SEATS, look.clock) * look.breath * 2f * unit
                val half = length / 2 * (0.2f + 0.8f * grown)
                drawPath(
                    segmentPath(
                        size.center(), middle - half + lift, middle + half + lift,
                        mid - pitch * squeeze / 2, pitch * squeeze,
                        gap = dimens.gap.value * unit, corner = dimens.corner.value * unit
                    ),
                    neutral, alpha = 0.32f * grown * shown
                )
            }
        }
    }

    if (look.blocks > 0f) {
        repeat(4) { i ->
            val done = (look.waited * 4 - i).coerceIn(0f, 1f)
            val gap = 8f * unit
            drawPath(
                segmentPath(
                    size.center(), outer - length + unit / 2, outer - unit / 2, i * 90f, 90f,
                    gap = gap, corner = 3f * unit
                ),
                neutral, alpha = 0.5f * look.blocks, style = Stroke(unit)
            )
            // Ein Block füllt sich im Uhrzeigersinn, so weit die Wartezeit wirklich vorbei ist.
            if (done > 0f) {
                val edge = gap / 2 / middle * 180f / PI.toFloat()
                drawPath(
                    segmentPath(
                        size.center(), outer - length, outer, i * 90f + edge, (90f - 2 * edge) * done,
                        gap = 0f, corner = minOf(3f, 3f * done) * unit
                    ),
                    accent, alpha = look.blocks
                )
            }
        }
    }
}

/** Breite der offenen Stelle bei der Upload-Frage, in Grad. */
private const val OPENING = 70f
