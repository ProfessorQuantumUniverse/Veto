package com.quantum_prof.vtscansuite.screenshots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.DemoReports
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.ui.components.votering.ballotsOf
import com.quantum_prof.vtscansuite.ui.components.votering.toTally
import com.quantum_prof.vtscansuite.ui.results.VerdictHero
import com.quantum_prof.vtscansuite.ui.results.VerdictReveal
import com.quantum_prof.vtscansuite.ui.results.verdictStyleFor
import com.quantum_prof.vtscansuite.ui.results.verdictText
import com.quantum_prof.vtscansuite.ui.theme.expressive
import org.junit.Test
import org.robolectric.annotation.Config

/** Die Verkündung als Filmstreifen: feste Zeitpunkte statt laufender Uhr. */
@Config(qualifiers = "w1840dp-h420dp-mdpi")
class VerdictFramesTest : ScreenshotTest() {

    private fun strip(name: String, report: FileReportResponse, dark: Boolean) {
        show(dark) {
            val attr = report.data.attributes
            val tally = attr.lastAnalysisStats.toTally()
            Row(Modifier.padding(8.dp), Arrangement.spacedBy(8.dp)) {
                listOf(100f, 500f, 800f, 930f, 1040f, 1250f).forEach { time ->
                    Box(Modifier.width(296.dp)) {
                        VerdictHero(
                            style = verdictStyleFor(tally, MaterialTheme.expressive),
                            text = verdictText(LocalResources.current, tally),
                            ballots = ballotsOf(attr.lastAnalysisResults.values, attr.lastAnalysisStats),
                            tally = tally,
                            threatLabel = null,
                            reveal = VerdictReveal(time = { time })
                        )
                    }
                }
            }
        }
        capture("frames-$name-${if (dark) "dark" else "light"}")
    }

    @Test fun clean_light() = strip("0-vetoes", DemoReports.clean, dark = false)
    @Test fun one_dark() = strip("1-veto", DemoReports.oneVeto, dark = true)
    @Test fun three_dark() = strip("3-vetoes", DemoReports.threeVetoes, dark = true)
    @Test fun forty_light() = strip("40-vetoes", DemoReports.fortyVetoes, dark = false)
}
