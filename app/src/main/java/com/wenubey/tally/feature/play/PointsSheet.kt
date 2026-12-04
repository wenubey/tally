package com.wenubey.tally.feature.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wenubey.tally.core.designsystem.PlayerAvatar
import com.wenubey.tally.core.designsystem.formatSigned
import com.wenubey.tally.core.designsystem.tabularNumbers

private const val MAX_DIGITS = 5

/** Pure keypad logic, kept out of the composable so it can be unit-tested. */
internal object Keypad {
    fun type(current: String, digit: Char): String =
        if (current.length >= MAX_DIGITS) current else (current + digit).trimStart('0')

    fun erase(current: String): String = current.dropLast(1)

    fun value(digits: String, negative: Boolean): Int {
        val magnitude = digits.toIntOrNull() ?: 0
        return if (negative) -magnitude else magnitude
    }
}

/**
 * Keypad for a player's points. With [editRound] unset it adds to the current round;
 * with it set it replaces that round's points, starting from [initialPoints] (saving 0 clears them).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointsSheet(
    player: PlayerScoreUi,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    editRound: Int? = null,
    initialPoints: Int = 0,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    val editing = editRound != null
    // Input-in-progress is UI element state: it lives here until the user confirms.
    var digits by rememberSaveable(player.id, editRound) {
        mutableStateOf(if (initialPoints == 0) "" else kotlin.math.abs(initialPoints).toString())
    }
    var negative by rememberSaveable(player.id, editRound) { mutableStateOf(initialPoints < 0) }
    val value = Keypad.value(digits, negative)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayerAvatar(player.name, player.colorIndex, size = 36.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(player.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (editing) "Round $editRound" else "Total ${player.total}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = if (digits.isEmpty()) "0" else formatSigned(value),
                style = MaterialTheme.typography.displayLarge.tabularNumbers(),
                color = when {
                    value > 0 -> MaterialTheme.colorScheme.primary
                    value < 0 -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("KeypadValue"),
            )

            // Quick amounts add straight to the current round, so they only make sense when adding.
            if (!editing) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(5, 10, 20, 50).forEach { quick ->
                    SuggestionChip(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            onConfirm(if (negative) -quick else quick)
                        },
                        label = {
                            Text(
                                formatSigned(if (negative) -quick else quick),
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("±", "0", "⌫"))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { key ->
                            KeypadKey(
                                key = key,
                                negative = negative,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                    when (key) {
                                        "±" -> negative = !negative
                                        "⌫" -> digits = Keypad.erase(digits)
                                        else -> digits = Keypad.type(digits, key.first())
                                    }
                                },
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onConfirm(value)
                },
                enabled = if (editing) value != initialPoints else value != 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("KeypadConfirm"),
            ) {
                Text(
                    when {
                        editing && value == 0 -> "Clear round $editRound"
                        editing -> "Save ${formatSigned(value)}"
                        value > 0 -> "Add $value"
                        value < 0 -> "Subtract ${-value}"
                        else -> "Enter points"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun KeypadKey(key: String, negative: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = when (key) {
        "±" -> if (negative) "Switch to adding points" else "Switch to subtracting points"
        "⌫" -> "Delete digit"
        else -> null
    }
    val subtracting = key == "±" && negative
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = if (subtracting) {
            ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        } else {
            ButtonDefaults.filledTonalButtonColors()
        },
        modifier = modifier
            .aspectRatio(2f)
            .testTag("Key-$key"),
    ) {
        when (key) {
            "⌫" -> Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = description)
            "±" -> Text(
                "+/\u2212",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.clearAndSetSemantics { contentDescription = description.orEmpty() },
            )
            else -> Text(key, style = MaterialTheme.typography.headlineSmall)
        }
    }
}
