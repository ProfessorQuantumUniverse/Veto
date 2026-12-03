// ui/adaptive/AdaptiveLayout.kt
package com.quantum_prof.vtscansuite.ui.adaptive

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Breite des Fensters, nicht des Geräts: dieselbe App kann auf einem Tablet im Splitscreen
 * kompakt sein. Die Grenzen entsprechen den Material-Fensterklassen (600 dp und 840 dp).
 */
enum class WidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED;

    companion object {
        const val MEDIUM_MIN_DP = 600
        const val EXPANDED_MIN_DP = 840

        fun fromDp(widthDp: Int): WidthClass = when {
            widthDp < MEDIUM_MIN_DP -> COMPACT
            widthDp < EXPANDED_MIN_DP -> MEDIUM
            else -> EXPANDED
        }
    }
}

/**
 * Wie die Oberfläche sich dem Fenster anpasst. Alles hier ist reine Rechnung (ohne Android-
 * Objekte), damit sie sich ohne Gerät testen lässt; [rememberAdaptiveInfo] füllt die Werte aus
 * der aktuellen Konfiguration.
 */
@Immutable
data class AdaptiveInfo(
    val widthDp: Int,
    val isTelevision: Boolean
) {
    val widthClass: WidthClass get() = WidthClass.fromDp(widthDp)

    /** Schmale Navigationsleiste links: auf Fernsehern immer, sonst ab mittlerer Fensterbreite. */
    val useNavigationRail: Boolean get() = isTelevision || widthClass != WidthClass.COMPACT

    /** Spalten der Startseite: eine auf dem Telefon, zwei auf breiten Fenstern. */
    val homeColumns: Int get() = if (useNavigationRail) 2 else 1

    /** Breite der Navigationsleiste (die Material-Vorgabe), 0 ohne Leiste. */
    val railWidthDp: Int get() = if (useNavigationRail) RAIL_WIDTH_DP else 0

    /** Obergrenze für die Breite des Inhalts, damit Formulare und Listen nicht ausufern. */
    val contentMaxWidthDp: Int
        get() = when {
            isTelevision -> TV_CONTENT_MAX_DP
            widthClass == WidthClass.EXPANDED -> EXPANDED_CONTENT_MAX_DP
            widthClass == WidthClass.MEDIUM -> MEDIUM_CONTENT_MAX_DP
            else -> Int.MAX_VALUE
        }

    /**
     * Seitlicher Rand, der den Inhalt neben der Leiste mittig hält, wenn das Fenster breiter
     * ist als [contentMaxWidthDp]. Nie negativ.
     */
    val contentSidePaddingDp: Int
        get() {
            if (contentMaxWidthDp == Int.MAX_VALUE) return 0
            return ((widthDp - railWidthDp - contentMaxWidthDp) / 2).coerceAtLeast(0)
        }

    /**
     * Sicherer Bereich: Fernseher zeigen am Rand oft weniger an (Overscan). Die Android-TV-
     * Richtlinie nennt 5 % Rand, bei 960 x 540 dp also etwa 48 dp seitlich und 27 dp oben und unten.
     */
    val safeAreaHorizontalDp: Int get() = if (isTelevision) TV_SAFE_HORIZONTAL_DP else 0
    val safeAreaVerticalDp: Int get() = if (isTelevision) TV_SAFE_VERTICAL_DP else 0

    fun safeAreaPadding(): PaddingValues =
        PaddingValues(horizontal = safeAreaHorizontalDp.dp, vertical = safeAreaVerticalDp.dp)

    companion object {
        const val RAIL_WIDTH_DP = 80
        const val MEDIUM_CONTENT_MAX_DP = 720
        const val EXPANDED_CONTENT_MAX_DP = 840
        const val TV_CONTENT_MAX_DP = 880
        const val TV_SAFE_HORIZONTAL_DP = 48
        const val TV_SAFE_VERTICAL_DP = 27
    }
}

/** Läuft die App auf einem Fernseher? Maßgeblich ist der UI-Modus, nicht die Bildschirmgröße. */
fun isTelevisionUiMode(uiMode: Int): Boolean =
    (uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION

/**
 * Misst das Fenster der App, nicht den Bildschirm: im Splitscreen oder in einem freien Fenster
 * zählt nur der Platz, den Veto tatsächlich hat.
 */
@Composable
fun rememberAdaptiveInfo(): AdaptiveInfo {
    val uiMode = LocalConfiguration.current.uiMode
    val density = LocalDensity.current
    val widthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp().value.toInt() }
    return remember(widthDp, uiMode) {
        AdaptiveInfo(widthDp = widthDp, isTelevision = isTelevisionUiMode(uiMode))
    }
}

/**
 * Rahmen für Vollbild-Bildschirme ohne eigene Navigationsleiste (Einführung, Ergebnisse): hält
 * den Inhalt auf breiten Fenstern mittig und begrenzt, und lässt am Fernseher den Overscan-Rand frei.
 * Auf dem Telefon ändert er nichts.
 */
@Composable
fun AdaptiveContentFrame(
    modifier: Modifier = Modifier,
    info: AdaptiveInfo = rememberAdaptiveInfo(),
    content: @Composable () -> Unit
) {
    val maxWidth = if (info.contentMaxWidthDp == Int.MAX_VALUE) Dp.Infinity else info.contentMaxWidthDp.dp
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(info.safeAreaPadding()),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(modifier = Modifier.fillMaxHeight().widthIn(max = maxWidth)) {
            content()
        }
    }
}
