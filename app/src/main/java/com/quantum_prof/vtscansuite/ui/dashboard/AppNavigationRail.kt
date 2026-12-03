// ui/dashboard/AppNavigationRail.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.ui.adaptive.focusRing
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic

/** Reihenfolge und Auswahl der Ziele in der Navigationsleiste, ohne Oberfläche und damit testbar. */
object RailDestinations {
    val screens: List<DashboardSubScreen> = listOf(
        DashboardSubScreen.Home,
        DashboardSubScreen.UrlScan,
        DashboardSubScreen.CustomFileScan,
        DashboardSubScreen.InstalledApps,
        DashboardSubScreen.SavedScans,
        DashboardSubScreen.Settings
    )

    /** Welches Ziel hervorgehoben ist: die Upload-Durchsicht gehört zu den installierten Apps. */
    fun selectedFor(current: DashboardSubScreen): DashboardSubScreen =
        if (current == DashboardSubScreen.UploadReview) DashboardSubScreen.InstalledApps else current
}

private data class RailItem(val screen: DashboardSubScreen, val label: Int, val icon: ImageVector)

private val railItems = listOf(
    RailItem(DashboardSubScreen.Home, R.string.nav_home, Icons.Default.Home),
    RailItem(DashboardSubScreen.UrlScan, R.string.nav_links, Icons.Default.TravelExplore),
    RailItem(DashboardSubScreen.CustomFileScan, R.string.nav_files, Icons.Default.Description),
    RailItem(DashboardSubScreen.InstalledApps, R.string.nav_apps, Icons.Default.Android),
    RailItem(DashboardSubScreen.SavedScans, R.string.nav_saved, Icons.Default.Bookmark),
    RailItem(DashboardSubScreen.Settings, R.string.nav_settings, Icons.Default.Settings)
)

/**
 * Schmale Navigationsleiste am linken Rand für Tablets und Fernseher. Sie ersetzt nicht die
 * Startseite, sondern verkürzt den Weg zu den Bereichen; auf dem Telefon gibt es sie nicht.
 *
 * Die Einträge scrollen, falls ein niedriger Bildschirm (etwa 540 dp am Fernseher) nicht alle
 * zeigt. Jeder Eintrag hat einen Fokusrahmen für die Fernbedienung.
 */
@Composable
fun AppNavigationRail(
    selected: DashboardSubScreen,
    onSelect: (DashboardSubScreen) -> Unit,
    modifier: Modifier = Modifier,
    /** Wohin "Rechts" auf der Fernbedienung führt: in den Inhalt, nicht in die obere Leiste. */
    contentFocus: FocusRequester? = null
) {
    val view = LocalView.current
    val current = RailDestinations.selectedFor(selected)
    val railDescription = stringResource(R.string.nav_rail_description)
    val labels = railItems.map { stringResource(it.label) }
    val itemWidth = railItemWidth(labels)
    NavigationRail(modifier = modifier.fillMaxHeight().semantics { contentDescription = railDescription }) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            railItems.forEachIndexed { index, item ->
                val label = labels[index]
                NavigationRailItem(
                    selected = item.screen == current,
                    onClick = {
                        triggerHaptic(view, HapticType.CLICK)
                        onSelect(item.screen)
                    },
                    icon = { Icon(item.icon, contentDescription = null) },
                    label = { Text(label) },
                    alwaysShowLabel = true,
                    modifier = Modifier
                        .width(itemWidth)
                        .focusRing()
                        .focusProperties { if (contentFocus != null) right = contentFocus }
                )
            }
        }
    }
}

/**
 * Die tatsächliche Breite der Leiste in der aktuellen Sprache. Der Inhalt daneben muss genau
 * so weit eingerückt werden, sonst liegt eine breitere Leiste über seinem linken Rand.
 */
@Composable
fun navigationRailWidth(): Dp = railItemWidth(railItems.map { stringResource(it.label) })

/**
 * Breite jedes Eintrags: so breit wie die längste Beschriftung plus Rand, mindestens die 80 dp
 * der Material-Leiste. Sonst ragt eine lange Beschriftung (etwa "Ana sayfa", "Einstellungen")
 * über den Eintrag und damit über den Fokusrahmen hinaus. Auf Englisch bleibt es bei 80 dp.
 * Gemessen wird mit der Schrift der Leiste und der eingestellten Schriftgröße.
 */
@Composable
private fun railItemWidth(labels: List<String>): Dp {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium
    val density = LocalDensity.current
    val widest = labels.maxOf { measurer.measure(it, style).size.width }
    return maxOf(with(density) { widest.toDp() } + RAIL_LABEL_PADDING * 2, RAIL_MIN_ITEM_WIDTH)
}

/**
 * Abstand der Beschriftung zum Fokusrahmen, links und rechts. Der Rahmen ist eine Pille und die
 * Beschriftung sitzt unten, wo die Rundung schon etwa 5 dp einspringt; 16 dp lassen dort noch
 * gut 10 dp frei. Englisch ("Settings") bleibt damit bei 80 dp.
 */
private val RAIL_LABEL_PADDING = 16.dp

/** Breite eines Eintrags der Material-Navigationsleiste. */
private val RAIL_MIN_ITEM_WIDTH = 80.dp
