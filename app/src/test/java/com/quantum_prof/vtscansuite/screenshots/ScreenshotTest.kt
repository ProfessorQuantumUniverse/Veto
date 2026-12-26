package com.quantum_prof.vtscansuite.screenshots

import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.quantum_prof.vtscansuite.ui.theme.VTExpressTheme
import com.quantum_prof.vtscansuite.ui.wording.LocalWording
import com.quantum_prof.vtscansuite.ui.wording.Wording
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

internal const val PHONE = "w411dp-h891dp-xhdpi"
internal const val SMALL_PHONE = "w320dp-h640dp-xhdpi"

/** Aufnehmen und vergleichen: siehe `testOptions` in app/build.gradle.kts. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// SDK 35: 36 bräuchte in Robolectric Java 21, die CI baut mit 17.
@Config(sdk = [35], application = Application::class, qualifiers = PHONE)
abstract class ScreenshotTest {

    protected val compose = createAndroidComposeRule<ComponentActivity>()

    // Meldet die leere Activity nur hier an. Das übliche ui-test-manifest käme in die Debug-APK.
    private val activity = object : ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<Application>()
            shadowOf(app.packageManager)
                .addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(activity).around(compose)

    protected fun capture(name: String) = compose.onRoot().captureRoboImage(
        "src/test/screenshots/$name.png",
        RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.001f))
    )

    protected fun show(
        dark: Boolean = false,
        wording: Wording = Wording.VETO,
        content: @Composable () -> Unit
    ) = compose.setContent {
        CompositionLocalProvider(LocalWording provides wording) {
            VTExpressTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background, content = content)
            }
        }
    }
}
