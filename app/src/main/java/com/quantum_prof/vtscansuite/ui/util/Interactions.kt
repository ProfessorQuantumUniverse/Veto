// ui/util/Interactions.kt
package com.quantum_prof.vtscansuite.ui.util

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Animierter Druck-Maßstab (Material-„squish"): liefert einen Skalierungswert,
 * der beim Drücken sanft einfedert. Gelesen wird er erst beim Zeichnen, damit nicht in jedem
 * Bild die ganze Karte neu zusammengesetzt wird. Für die [interactionSource] eines klickbaren
 * Composables (z. B. `Card(onClick=…, interactionSource=…)`).
 */
@Composable
fun pressScale(
    interactionSource: MutableInteractionSource,
    scaleDown: Float = 0.97f
): () -> Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    return scale::value
}

/** Bequemer Modifier für Skalierung anhand des [pressScale]-Werts. */
fun Modifier.scaleOnPress(scale: () -> Float): Modifier =
    graphicsLayer { scaleX = scale(); scaleY = scale() }
