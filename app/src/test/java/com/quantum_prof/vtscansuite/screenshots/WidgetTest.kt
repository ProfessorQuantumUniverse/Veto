package com.quantum_prof.vtscansuite.screenshots

import android.app.Application
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.test.core.app.ApplicationProvider
import com.quantum_prof.vtscansuite.DemoApps
import com.quantum_prof.vtscansuite.MainActivity
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.ui.dashboard.appRingOf
import com.quantum_prof.vtscansuite.ui.wording.Wording
import com.quantum_prof.vtscansuite.widget.WidgetState
import com.quantum_prof.vtscansuite.widget.WidgetView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Das Widget in beiden Größen: nur gespeicherte Zahlen, ein festes Datum, nie ein App-Name. */
class WidgetTest : ScreenshotTest() {
    private val context: Context get() = ApplicationProvider.getApplicationContext<Application>()
    private val apps = DemoApps.apps(58)

    private fun state(wording: Wording = Wording.VETO, hasKey: Boolean = true, checked: Boolean = true) = WidgetState(
        ring = appRingOf(apps, if (checked) DemoApps.mixed(apps) else emptyMap()),
        lastCheck = if (checked) 1_750_000_000_000 else null,
        hasKey = hasKey,
        wording = wording
    )

    private fun inflate(views: RemoteViews): View = views.apply(context, FrameLayout(context))

    private fun texts(view: View): List<String> = when {
        view.visibility != View.VISIBLE -> emptyList()
        view is TextView -> listOf(view.text.toString())
        view is ViewGroup -> (0 until view.childCount).flatMap { texts(view.getChildAt(it)) }
        else -> emptyList()
    }

    private fun picture(name: String, state: WidgetState) {
        val view = WidgetView(context, state)
        show {
            Column(Modifier.background(Color(0xFF6A7A8A)).padding(12.dp), Arrangement.spacedBy(12.dp)) {
                AndroidView({ inflate(view.small()) }, Modifier.size(110.dp))
                AndroidView({ inflate(view.small()) }, Modifier.size(170.dp))
                AndroidView({ inflate(view.wide(isTall = false)) }, Modifier.size(250.dp, 110.dp))
                AndroidView({ inflate(view.wide()) }, Modifier.size(350.dp, 170.dp))
            }
        }
        capture("widget-$name")
    }

    @Test fun light() = picture("light", state())
    @Test @Config(qualifiers = "+night") fun dark() = picture("dark-detection", state(Wording.DETECTION))
    @Test fun noKey() = picture("no-key", state(hasKey = false))
    @Test @Config(qualifiers = "+night") fun unchecked() = picture("unchecked", state(checked = false))

    @Test
    fun largeText() {
        RuntimeEnvironment.setFontScale(1.5f)
        picture("large-text", state())
    }

    @Test
    fun wide_saysTheNumbersAndADate() {
        assertEquals(
            listOf("2 with vetoes · 1 with doubts · 3 unknown", "41 of 58 checked · Jun 15, 2025", "Link", "File"),
            texts(inflate(WidgetView(context, state()).wide()))
        )
        assertEquals("2 with detections", texts(inflate(WidgetView(context, state(Wording.DETECTION)).small())).first())
    }

    @Test
    fun noAppName_isEverShown() {
        val view = WidgetView(context, state())
        listOf(view.small(), view.wide(), view.wide(isTall = false)).map(::inflate).forEach { root ->
            val all = texts(root).joinToString() + root.contentDescription
            apps.forEach { assertFalse(it.name in all || it.packageName in all) }
        }
    }

    @Test
    fun withoutKeyOrChecks_nothingIsPretended() {
        assertEquals(listOf("API key required"), texts(inflate(WidgetView(context, state(hasKey = false)).wide())))
        assertEquals(
            listOf("Your apps haven’t been checked yet."),
            texts(inflate(WidgetView(context, state(checked = false)).small()))
        )
    }

    @Test
    fun taps_openTheRightPlace() {
        val root = inflate(WidgetView(context, state()).wide())
        for ((id, action) in listOf(
            android.R.id.background to MainActivity.ACTION_OPEN_APPS,
            R.id.widget_link to MainActivity.ACTION_OPEN_LINK,
            R.id.widget_file to MainActivity.ACTION_OPEN_FILE
        )) {
            assertTrue(root.findViewById<View>(id).performClick())
            assertEquals(action, shadowOf(context as Application).nextStartedActivity?.action)
        }
    }
}
