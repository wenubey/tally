package com.wenubey.tally.feature.play

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** How long a press must last before it starts repeating. */
internal const val HOLD_START_DELAY_MS = 400L

/** Pause before repeat number [step] (0-based): starts gentle, then speeds up the longer you hold. */
internal fun holdRepeatDelayMs(step: Int): Long = when {
    step < 5 -> 180L
    step < 15 -> 100L
    step < 40 -> 60L
    else -> 35L
}

/**
 * An icon button that fires [onTap] on a normal tap. Held down past [HOLD_START_DELAY_MS], it calls
 * [onRepeat] at an accelerating pace instead (with `first = true` on the first step of each hold)
 * until the finger lifts or slides off. A hold never also counts as a tap.
 */
@Composable
fun HoldToRepeatIconButton(
    icon: ImageVector,
    contentDescription: String,
    onTap: () -> Unit,
    onRepeat: (first: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var holding by remember { mutableStateOf(false) }
    val currentOnRepeat by rememberUpdatedState(onRepeat)

    LaunchedEffect(pressed) {
        if (pressed) {
            delay(HOLD_START_DELAY_MS)
            holding = true
            var step = 0
            while (true) {
                currentOnRepeat(step == 0)
                delay(holdRepeatDelayMs(step++))
            }
        } else {
            // Runs after the release's click, which `holding` has already swallowed.
            holding = false
        }
    }

    FilledTonalIconButton(
        onClick = { if (!holding) onTap() },
        interactionSource = interactionSource,
        modifier = modifier.size(48.dp),
    ) {
        Icon(icon, contentDescription = contentDescription)
    }
}
