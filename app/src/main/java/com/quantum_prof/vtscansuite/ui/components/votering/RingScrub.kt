// ui/components/votering/RingScrub.kt
package com.quantum_prof.vtscansuite.ui.components.votering

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * Den Ring abtasten: kurz halten, dann entlangfahren. [seat] ist das Segment unter dem Finger,
 * -1 solange das Urteil in der Mitte steht.
 *
 * TalkBack geht denselben Weg wie an einem Schieberegler: Wischen nach oben oder unten wandert
 * von Engine zu Engine.
 */
@Stable
class RingScrub internal constructor(
    val count: Int,
    private val scope: CoroutineScope,
    /** „Kaspersky: Trojan.Generic“ */
    private val spoken: (Int) -> String,
    private val isRaised: (Int) -> Boolean,
    private val onTick: (Int) -> Unit,
    private val onOpen: (Int) -> Unit,
    private val openLabel: String,
    private val verdict: String
) {
    var seat by mutableIntStateOf(-1)
        private set

    /** Ob der Ring schon einmal abgetastet wurde. Dann hat der Hinweis ausgedient. */
    var used by mutableStateOf(false)
        private set

    /** Stelle des Fingers in Segmenten, stufenlos. */
    private var position by mutableFloatStateOf(0f)
    private val hold = Animatable(0f)
    private var release: Job? = null

    internal val grip: Float get() = hold.value

    /** 1 unter dem Finger, die Hälfte beim Nachbarn, danach nichts. */
    internal fun lift(index: Int): Float = liftOf(index, position, count) * grip

    private fun moveTo(target: Float) {
        position = target
        val next = target.toInt().coerceIn(0, count - 1)
        if (next != seat) {
            seat = next
            onTick(next)
        }
    }

    internal fun grab(target: Float) {
        used = true
        release?.cancel()
        moveTo(target)
        scope.launch { hold.animateTo(1f, tween(120)) }
    }

    internal fun drag(target: Float) = moveTo(target)

    /** Das zuletzt berührte Segment bleibt noch lesbar, dann kommt das Urteil zurück. */
    internal fun letGo() {
        release?.cancel()
        release = scope.launch {
            delay(LINGER_MS)
            seat = -1
            hold.animateTo(0f, tween(160))
        }
    }

    internal fun tap(target: Float) {
        val hit = nearestRaised(target)
        if (hit >= 0) onOpen(hit)
    }

    /** Ein Segment ist nur wenige Millimeter breit: Knapp daneben zählt auch. */
    private fun nearestRaised(target: Float): Int {
        val seat = target.toInt().coerceIn(0, count - 1)
        return listOf(seat, (seat + 1) % count, (seat + count - 1) % count).firstOrNull(isRaised) ?: -1
    }

    internal fun SemanticsPropertyReceiver.spokenSeats() {
        // Stufe 0 ist das Urteil, danach kommt jede Engine einmal.
        progressBarRangeInfo = ProgressBarRangeInfo(seat + 1f, 0f..count.toFloat(), count - 1)
        stateDescription = if (seat < 0) verdict else spoken(seat)
        setProgress { value ->
            val next = value.roundToInt().coerceIn(0, count) - 1
            if (next == seat) return@setProgress false
            release?.cancel()
            used = true
            seat = next
            position = next + 0.5f
            scope.launch { hold.snapTo(if (next < 0) 0f else 1f) }
            true
        }
        if (seat >= 0 && isRaised(seat)) {
            onClick(openLabel) {
                onOpen(seat)
                true
            }
        }
    }

    companion object {
        /** So weit wächst das Segment unter dem Finger, in dp des großen Rings. */
        internal const val LIFT = 4f
        internal const val HOLD_MS = 200L
        private const val LINGER_MS = 1_000L

        internal fun liftOf(index: Int, position: Float, count: Int): Float {
            val straight = abs(index + 0.5f - position)
            val distance = minOf(straight, count - straight)
            return (1f - distance / 2f).coerceAtLeast(0f)
        }

        /** Stelle im Ring in Segmenten, im Uhrzeigersinn ab 12 Uhr; null zu nah an der Mitte. */
        internal fun positionOf(touch: Offset, size: IntSize, count: Int, from: Float): Float? {
            val x = touch.x - size.width / 2f
            val y = touch.y - size.height / 2f
            val radius = minOf(size.width, size.height) / 2f
            if (x * x + y * y < radius * radius * from * from) return null
            val turn = (atan2(x, -y) / (2 * PI.toFloat()) + 1f) % 1f
            return turn * count
        }
    }
}

@Composable
fun rememberRingScrub(
    count: Int,
    key: Any?,
    spoken: (Int) -> String,
    isRaised: (Int) -> Boolean,
    onTick: (Int) -> Unit,
    onOpen: (Int) -> Unit,
    openLabel: String,
    verdict: String
): RingScrub {
    val scope = rememberCoroutineScope()
    return remember(key, verdict) { RingScrub(count, scope, spoken, isRaised, onTick, onOpen, openLabel, verdict) }
}

/** Ab hier gilt eine Berührung dem Ring und nicht der Mitte, als Anteil des Halbmessers. */
private const val BAND = 0.55f

/** Während des Fahrens darf der Finger weiter nach innen geraten. */
private const val LOOSE = 0.2f

/**
 * Wer sofort losfährt, will scrollen: Erst nach [RingScrub.HOLD_MS] Stillhalten gehört der
 * Finger dem Ring. Vorher wird nichts verbraucht.
 */
fun Modifier.scrubbable(scrub: RingScrub): Modifier = pointerInput(scrub) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val start = RingScrub.positionOf(down.position, size, scrub.count, BAND) ?: return@awaitEachGesture
        var released = false
        val interrupted = withTimeoutOrNull(RingScrub.HOLD_MS) {
            while (true) {
                val change = next(down.id) ?: return@withTimeoutOrNull true
                if (change.changedToUp()) {
                    released = true
                    return@withTimeoutOrNull true
                }
                if (change.isConsumed || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    return@withTimeoutOrNull true
                }
            }
            @Suppress("UNREACHABLE_CODE") true
        }
        if (released) scrub.tap(start)
        if (interrupted != null) return@awaitEachGesture

        scrub.grab(start)
        try {
            while (true) {
                val change = next(down.id) ?: break
                if (change.changedToUp()) {
                    change.consume()
                    break
                }
                change.consume()
                RingScrub.positionOf(change.position, size, scrub.count, LOOSE)?.let(scrub::drag)
            }
        } finally {
            scrub.letGo()
        }
    }
}

private suspend fun AwaitPointerEventScope.next(id: PointerId): PointerInputChange? =
    awaitPointerEvent().changes.firstOrNull { it.id == id }
