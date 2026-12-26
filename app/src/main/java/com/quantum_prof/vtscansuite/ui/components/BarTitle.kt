// ui/components/BarTitle.kt
package com.quantum_prof.vtscansuite.ui.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Titel für die Kopfzeile. Die Leiste ist immer gleich hoch, deshalb wird der Titel bei
 * großer Schrift und schmalem Display kleiner, statt umzubrechen und abgeschnitten zu werden.
 */
@Composable
fun BarTitle(text: String) {
    val style = MaterialTheme.typography.titleLarge
    BasicText(
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = style.copy(
            color = LocalContentColor.current,
            fontWeight = FontWeight.Black,
            lineHeight = TextUnit.Unspecified
        ),
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp)
    )
}
