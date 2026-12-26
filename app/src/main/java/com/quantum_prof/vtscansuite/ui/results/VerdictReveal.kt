// ui/results/VerdictReveal.kt
package com.quantum_prof.vtscansuite.ui.results

import android.animation.ValueAnimator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.LocalView
import com.quantum_prof.vtscansuite.ui.components.votering.RingAtRest
import com.quantum_prof.vtscansuite.ui.components.votering.RingTimeline
import com.quantum_prof.vtscansuite.ui.components.votering.VoteTally
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
import kotlin.coroutines.coroutineContext

/** Höchstens so viele Millisekunden rückt die Verkündung pro Bild vor. */
private const val LONGEST_FRAME = 64f

/**
 * Die Verkündung eines Urteils. [time] läuft durch die [RingTimeline] und wird nur beim
 * Zeichnen gelesen, damit der Bericht währenddessen nicht neu aufgebaut wird.
 */
@Stable
class VerdictReveal(
    val time: () -> Float,
    /** Frisches Ergebnis: TalkBack sagt es einmal an. */
    val isNew: Boolean = false,
    val skip: () -> Unit = {}
) {
    val isRunning: Boolean get() = time() < RingTimeline.END

    /** Karte, Texte und der Rest des Berichts erscheinen erst mit dem Urteil. */
    fun verdict(): Float = RingTimeline.verdict(time())

    companion object {
        val Done = VerdictReveal(RingAtRest)
    }
}

/**
 * @param animate nur direkt nach einem neuen Scan, sonst steht das Ergebnis sofort da.
 * @param ready erst wenn der Bildschirmwechsel vorbei ist, beginnt die Stille.
 */
@Composable
fun rememberVerdictReveal(animate: Boolean, ready: Boolean, tally: VoteTally): VerdictReveal {
    // Ohne eine einzige Stimme gibt es nichts zu verkünden.
    val isNew = remember { animate && tally.total > 0 }
    val time = remember {
        mutableFloatStateOf(if (isNew && ValueAnimator.areAnimatorsEnabled()) 0f else RingTimeline.END)
    }
    val view = LocalView.current

    if (isNew) {
        LaunchedEffect(ready) {
            if (!ready) return@LaunchedEffect
            val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
            var last = withFrameNanos { it }
            while (time.floatValue < RingTimeline.END) {
                val now = withFrameNanos { it }
                // Hakt ein Bild, wartet das Urteil lieber kurz, als die Vetos zu überspringen.
                val passed = ((now - last) / 1_000_000f).coerceAtMost(LONGEST_FRAME)
                last = now
                time.floatValue =
                    if (scale > 0f) (time.floatValue + passed / scale).coerceAtMost(RingTimeline.END)
                    else RingTimeline.END
            }
        }
        LaunchedEffect(Unit) {
            val beats = if (tally.vetoes > 0) RingTimeline.hits(tally.vetoes) else listOf(RingTimeline.CAST_END)
            val type = if (tally.vetoes > 0) HapticType.WARNING else HapticType.SUCCESS
            var played = 0
            snapshotFlow { time.floatValue }.collect { now ->
                // Übersprungen oder ohne Animationen: ein Schlag genügt.
                val due = if (now >= RingTimeline.END) minOf(1, beats.size) else beats.count { now >= it }
                if (due > played) {
                    triggerHaptic(view, type)
                    played = due
                }
            }
        }
    }
    return remember {
        VerdictReveal(
            time = { time.floatValue },
            isNew = isNew,
            skip = { time.floatValue = RingTimeline.END }
        )
    }
}
