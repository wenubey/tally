package com.wenubey.tally.feature.play

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wenubey.tally.core.designsystem.PlayerAvatar
import com.wenubey.tally.core.designsystem.RollingNumber
import com.wenubey.tally.core.designsystem.formatSigned

/**
 * One player's row on the scoreboard: −/+ either side of the total (tap for one point, hold to keep
 * counting), and a tap on the total opens the keypad for bigger numbers.
 */
@Composable
fun ScoreCard(
    player: PlayerScoreUi,
    onAdjust: (Int) -> Unit,
    onHoldStep: (points: Int, first: Boolean) -> Unit,
    onOpenKeypad: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val borderColor by animateColorAsState(
        if (player.isLeader) MaterialTheme.colorScheme.tertiary else Color.Transparent,
        label = "leaderBorder",
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(2.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ScoreCard-${player.name}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        ) {
            PlayerAvatar(player.name, player.colorIndex, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        player.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    AnimatedVisibility(
                        visible = player.isLeader,
                        enter = scaleIn() + fadeIn(),
                        exit = scaleOut() + fadeOut(),
                    ) {
                        LeaderChip(Modifier.padding(start = 6.dp))
                    }
                }
                Text(
                    text = if (player.roundPoints == 0) "No points this round" else "${formatSigned(player.roundPoints)} this round",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HoldToRepeatIconButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Subtract 1 from ${player.name}",
                onTap = {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onAdjust(-1)
                },
                onRepeat = { first ->
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                    onHoldStep(-1, first)
                },
                modifier = Modifier.testTag("Minus-${player.name}"),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClickLabel = "Enter points", role = Role.Button, onClick = onOpenKeypad)
                    .sizeIn(minWidth = 76.dp, minHeight = 56.dp)
                    .semantics { contentDescription = "${player.name}: ${player.total} points" }
                    .testTag("Total-${player.name}"),
            ) {
                RollingNumber(
                    value = player.total,
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            HoldToRepeatIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Add 1 to ${player.name}",
                onTap = {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onAdjust(1)
                },
                onRepeat = { first ->
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                    onHoldStep(1, first)
                },
                modifier = Modifier.testTag("Plus-${player.name}"),
            )
        }
    }
}

@Composable
private fun LeaderChip(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Icon(
                Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(3.dp))
            Text(
                "Lead",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}
