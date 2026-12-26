package com.quantum_prof.vtscansuite.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.ui.intro.IntroScreen
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Der erste Start: Feld und Knopf bleiben brauchbar, auch wenn die Tastatur den Platz nimmt. */
class IntroTest : ScreenshotTest() {
    private var room by mutableStateOf<Dp?>(null)
    private val saved = mutableListOf<String>()

    /** [left]: So viel Höhe lässt die Tastatur übrig. */
    private fun typeWith(left: Dp) {
        compose.mainClock.autoAdvance = false
        show {
            Box(room?.let { Modifier.requiredHeight(it) } ?: Modifier) {
                IntroScreen(onSaveApiKey = { saved += it }, onContinue = {})
            }
        }
        compose.mainClock.advanceTimeBy(4_000)
        field.performClick()
        room = left
        compose.mainClock.advanceTimeBy(1_000)
        field.performTextInput("demo")
        compose.mainClock.advanceTimeBy(500)
    }

    private val field get() = compose.onNode(hasSetTextAction())

    private fun fieldAndButtonWork() {
        field.assertIsDisplayed().assertHeightIsAtLeast(56.dp)
        compose.onNodeWithText("Get started").assertIsDisplayed().performClick()
        assertEquals(listOf("demo"), saved)
    }

    private fun first(name: String, dark: Boolean, at: Long) {
        compose.mainClock.autoAdvance = false
        show(dark) { IntroScreen(onSaveApiKey = {}, onContinue = {}) }
        compose.mainClock.advanceTimeBy(at)
        capture(name)
    }

    @Test fun light() = first("intro-light", false, 4_000)
    @Test fun dark() = first("intro-dark", true, 4_000)
    @Test fun closing() = first("intro-closing", false, 250)

    @Test
    fun keyboard_leavesFieldAndButton() {
        typeWith(400.dp)
        capture("intro-keyboard")
        fieldAndButtonWork()
    }

    @Test @Config(qualifiers = SMALL_PHONE)
    fun keyboard_smallPhone_largeText() {
        RuntimeEnvironment.setFontScale(2f)
        typeWith(300.dp)
        capture("intro-keyboard-small-large-text")
        fieldAndButtonWork()
    }
}
