package com.quantum_prof.vtscansuite

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.quantum_prof.vtscansuite.ui.dashboard.UrlScanScreen
import com.quantum_prof.vtscansuite.ui.dashboard.components.SharedUrlConfirmDialog
import com.quantum_prof.vtscansuite.ui.theme.VTExpressTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The link screen and the share confirmation on a device. Callbacks are recorded instead of
 * scanning, so no request can go to VirusTotal.
 */
@RunWith(AndroidJUnit4::class)
class UrlConsentUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun s(id: Int) = context.getString(id)

    private fun putOnClipboard(text: String) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("test", text))
        }
    }

    @Test
    fun clipboardIsOnlyUsedAfterTappingPasteAndNothingIsSentUntilAnalyze() {
        putOnClipboard("https://example.com/from-clipboard")
        val scanned = mutableListOf<String>()
        compose.setContent { VTExpressTheme { UrlScanScreen(apiKeySaved = true, onScan = { scanned += it }) } }

        // Opening the screen neither shows nor uses the clipboard.
        compose.onNodeWithText("https://example.com/from-clipboard").assertDoesNotExist()
        compose.onNodeWithText(s(R.string.url_analyze)).assertIsNotEnabled()

        // Paste fills the field for review; it does not start a check.
        compose.onNodeWithText(s(R.string.url_paste)).performClick()
        compose.onNode(hasSetTextAction()).assertTextContains("https://example.com/from-clipboard")
        compose.waitForIdle()
        assertEquals(emptyList<String>(), scanned)

        // Only the explicit "Analyze link" sends it.
        compose.onNodeWithText(s(R.string.url_analyze)).performClick()
        compose.waitForIdle()
        assertEquals(listOf("https://example.com/from-clipboard"), scanned)
    }

    @Test
    fun cancellingTheShareConfirmationChecksNothing() {
        var confirmed = 0
        var dismissed = 0
        compose.setContent {
            VTExpressTheme {
                SharedUrlConfirmDialog(
                    url = "https://example.com/shared", apiKeySaved = true,
                    onConfirm = { confirmed++ }, onDismiss = { dismissed++ }
                )
            }
        }
        compose.onNodeWithText("https://example.com/shared").assertExists()
        compose.onNodeWithText(s(R.string.share_confirm_title)).assertExists()
        compose.onNodeWithText(s(R.string.common_cancel)).performClick()
        compose.waitForIdle()
        assertEquals(0, confirmed)
        assertEquals(1, dismissed)
    }

    @Test
    fun confirmingTheShareRunsTheCheckOnceAndNeedsAKey() {
        var confirmed = 0
        compose.setContent {
            VTExpressTheme {
                SharedUrlConfirmDialog(url = "https://example.com/shared", apiKeySaved = true, onConfirm = { confirmed++ }, onDismiss = {})
            }
        }
        compose.onNodeWithText(s(R.string.share_confirm_check)).performClick()
        compose.waitForIdle()
        assertEquals(1, confirmed)
    }

    @Test
    fun withoutAKeyTheShareCannotBeConfirmed() {
        var confirmed = 0
        compose.setContent {
            VTExpressTheme {
                SharedUrlConfirmDialog(url = "https://example.com/shared", apiKeySaved = false, onConfirm = { confirmed++ }, onDismiss = {})
            }
        }
        compose.onNodeWithText(s(R.string.share_confirm_check)).assertIsNotEnabled()
        compose.onNodeWithText(s(R.string.share_confirm_no_key)).assertExists()
        assertEquals(0, confirmed)
    }
}
