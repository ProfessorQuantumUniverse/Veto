// ui/components/VetoShield.kt
package com.quantum_prof.vtscansuite.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp

/** Das Schild mit dem Haken aus dem App-Symbol (ic_launcher_foreground). */
private val shield by lazy {
    PathParser().parsePathString(
        "M54,22.5 L74,30 Q77,31 77,34 L77,53 C77,68 67,79 54,85 C41,79 31,68 31,53 L31,34 Q31,31 34,30 Z " +
            "M47.9,59.4 L40,51.4 L37.3,54.1 L47.9,64.7 L70.7,41.9 L68,39.3 Z"
    ).toPath().apply { fillType = PathFillType.EvenOdd }
}
private val shieldBounds = Rect(31f, 22.5f, 77f, 85f)

/** Zeichnet das Schild mittig in die Fläche, so hoch wie sie. */
internal fun DrawScope.drawShield(color: Color) {
    val scale = size.height / shieldBounds.height
    withTransform({
        translate(center.x - shieldBounds.center.x * scale, center.y - shieldBounds.center.y * scale)
        scale(scale, scale, pivot = Offset.Zero)
    }) { drawPath(shield, color) }
}

@Composable
fun VetoShield(color: Color, height: Dp, modifier: Modifier = Modifier) =
    Spacer(modifier.size(height).drawBehind { drawShield(color) })
