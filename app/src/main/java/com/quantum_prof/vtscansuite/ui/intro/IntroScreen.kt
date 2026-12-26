// ui/intro/IntroScreen.kt
package com.quantum_prof.vtscansuite.ui.intro

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt
import androidx.compose.animation.core.Animatable
import android.animation.ValueAnimator
import com.quantum_prof.vtscansuite.ui.components.VetoShield
import com.quantum_prof.vtscansuite.ui.components.votering.Ballot
import com.quantum_prof.vtscansuite.ui.components.votering.RingTimeline
import com.quantum_prof.vtscansuite.ui.components.votering.Vote
import com.quantum_prof.vtscansuite.ui.components.votering.VoteRing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.ui.components.PrimaryButton
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.VT_API_KEY_URL
import com.quantum_prof.vtscansuite.ui.util.openUrl
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic

/** So viele Plätze hat der Ring um das Schild. */
private const val LOGO_SEATS = 36

/**
 * Der erste Start: Der Ring schließt sich einmal um das Schild, darunter wird der API-Schlüssel
 * eingetragen. Wer schon einen hat, sieht diesen Bildschirm nie.
 */
@Composable
fun IntroScreen(
    onSaveApiKey: (String) -> Unit,
    onContinue: () -> Unit
) {
    val time = remember {
        Animatable(if (ValueAnimator.areAnimatorsEnabled()) RingTimeline.QUIET else RingTimeline.END)
    }
    LaunchedEffect(Unit) {
        time.animateTo(RingTimeline.END, tween((RingTimeline.END - RingTimeline.QUIET).toInt(), easing = LinearEasing))
    }

    val scroll = rememberScrollState()
    var fieldTop by remember { mutableIntStateOf(0) }
    var isTyping by remember { mutableStateOf(false) }
    // Mit der Tastatur wird der Platz knapp: Feld und Knopf rücken darüber. Passt beides nicht,
    // geht das Feld vor.
    LaunchedEffect(isTyping) {
        if (isTyping) snapshotFlow { minOf(fieldTop, scroll.maxValue) }.collectLatest { scroll.scrollTo(it) }
    }

    var viewTop by remember { mutableFloatStateOf(0f) }
    val gap = with(LocalDensity.current) { 12.dp.toPx() }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .onGloballyPositioned { viewTop = it.positionInRoot().y }
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Nichts wird gestaucht: Was nicht passt, lässt sich scrollen.
            .verticalScroll(scroll)
            .heightIn(min = maxHeight)
            .padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier)

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
        VoteRing(
            ballots = remember { List(LOGO_SEATS) { Ballot("", Vote.CLEAR) } },
            diameter = 176.dp,
            time = { time.value },
            description = ""
        ) { VetoShield(MaterialTheme.colorScheme.primary, height = 68.dp) }

        Spacer(Modifier.height(28.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Veto",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "The native, open source\nVirusTotal client.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        }

        ApiKeyOnboarding(
            onSaveApiKey = onSaveApiKey,
            onContinue = onContinue,
            fieldModifier = Modifier
                .onFocusChanged { isTyping = it.isFocused }
                .onGloballyPositioned {
                    // Über dem Feld bleibt etwas Luft für die Beschriftung.
                    fieldTop = (it.positionInRoot().y - viewTop + scroll.value - gap).roundToInt().coerceAtLeast(0)
                }
        )
    }
    }
}

@Composable
private fun ApiKeyOnboarding(
    onSaveApiKey: (String) -> Unit,
    onContinue: () -> Unit,
    @Suppress("ModifierParameter") // gilt dem Eingabefeld
    fieldModifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    var key by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Text(
            "Add your free VirusTotal API key to start scanning. Create a free account, open your profile menu (top-right) and choose “API key”, then paste it below.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        TextButton(
            onClick = {
                triggerHaptic(view, HapticType.CLICK)
                openUrl(context, VT_API_KEY_URL)
            }
        ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Get your API key", fontWeight = FontWeight.Bold)
        }
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            label = { Text("VirusTotal API key") },
            singleLine = true,
            modifier = fieldModifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            // Wie ein Passwort behandeln: standardmäßig verdeckt und ohne
            // Autokorrektur, damit die Tastatur den Key nicht lernt oder vorschlägt.
            visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false
            ),
            trailingIcon = {
                Row {
                    IconButton(onClick = { keyVisible = !keyVisible }) {
                        Icon(
                            if (keyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (keyVisible) "Hide key" else "Show key"
                        )
                    }
                    if (key.isNotEmpty()) {
                        IconButton(onClick = { key = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                }
            }
        )
        PrimaryButton(
            text = "Get started",
            icon = Icons.AutoMirrored.Filled.ArrowForward,
            enabled = key.isNotBlank(),
            onClick = {
                onSaveApiKey(key.trim())
                onContinue()
            },
            modifier = Modifier.fillMaxWidth()
        )
        TextButton(onClick = onContinue) {
            Text("Skip for now")
        }
    }
}
