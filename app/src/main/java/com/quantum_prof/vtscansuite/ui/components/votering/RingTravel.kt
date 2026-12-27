// ui/components/votering/RingTravel.kt
package com.quantum_prof.vtscansuite.ui.components.votering

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.quantum_prof.vtscansuite.ui.theme.Motion

/**
 * Der Weg des Rings zwischen zwei Bildschirmen: aus dem Scan-Fenster ins Urteil und aus einer
 * Liste in den Bericht und zurück.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Stable
class RingTravel(
    private val shared: SharedTransitionScope,
    private val visibility: AnimatedVisibilityScope,
    /**
     * Der Bericht, um den es geht. Nur seine Zeile reist; alle anderen bleiben gewöhnliche
     * Zeichnungen, damit lange Listen flüssig scrollen.
     */
    val report: String?
) {
    val isUnderway: Boolean get() = shared.isTransitionActive

    private val path = BoundsTransform { _, _ -> tween(Motion.DurationMedium, easing = Motion.Emphasized) }

    /** Zwischen Liste und Bericht: Es ist derselbe Ring, er wächst und schrumpft. */
    @Composable
    fun fromList(id: String): Modifier = with(shared) {
        Modifier.sharedElement(rememberSharedContentState("report-$id"), visibility, path)
    }

    /** Zwischen Scan-Fenster und Urteil: Die Punkte blenden an derselben Stelle ineinander. */
    @Composable
    fun fromScan(): Modifier = with(shared) {
        Modifier.sharedBounds(
            rememberSharedContentState("scan"), visibility,
            enter = fadeIn(tween(Motion.DurationShort)), exit = fadeOut(tween(Motion.DurationShort)),
            boundsTransform = path
        )
    }
}

val LocalRingTravel = staticCompositionLocalOf<RingTravel?> { null }

/**
 * Der Mini-Ring einer Listenzeile. Das Urteil steht daneben in Worten, deshalb liest TalkBack
 * ihn nicht noch einmal vor.
 *
 * @param report ID des Berichts, zu dem die Zeile führt.
 */
@Composable
fun ListRing(
    ballots: List<Ballot>,
    report: String?,
    modifier: Modifier = Modifier,
    /** Siehe [MiniVoteRing]. */
    opening: () -> Float = { 0f }
) {
    val travel = LocalRingTravel.current
    if (report == null || travel?.report != report) {
        MiniVoteRing(ballots, modifier, description = "", opening = opening)
        return
    }
    val colors = VoteRingDefaults.engines()
    // In Ruhe sieht die Zeile aus wie alle anderen.
    Box(modifier.then(travel.fromList(report)), propagateMinConstraints = true) {
        if (!travel.isUnderway) MiniVoteRing(ballots, description = "", opening = opening)
        else VoteRing(
            ballots = ballots,
            diameter = VoteRingDimens.Mini.diameter,
            colors = if (ballots.any { it.vote.isRaised }) colors.copy(
                clear = colors.clear.copy(alpha = MINI_FADED), undetected = colors.undetected.copy(alpha = MINI_FADED)
            ) else colors,
            description = "",
            growsFromMini = true
        )
    }
}
