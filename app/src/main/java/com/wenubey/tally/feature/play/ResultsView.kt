package com.wenubey.tally.feature.play

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wenubey.tally.core.designsystem.ConfettiBurst
import com.wenubey.tally.core.designsystem.LocalReducedMotion
import com.wenubey.tally.core.designsystem.PlayerAvatar
import com.wenubey.tally.core.designsystem.PlayerColors
import com.wenubey.tally.core.designsystem.tabularNumbers
import com.wenubey.tally.feature.games.joinNames

/** Final standings with the winner up top; confetti plays once when [celebrate] is set. */
@Composable
fun ResultsView(
    state: PlayUiState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val winners = state.winners
    val reducedMotion = LocalReducedMotion.current
    val trophyScale = remember { Animatable(if (state.celebrate && !reducedMotion) 0f else 1f) }
    LaunchedEffect(Unit) {
        trophyScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("Results"),
        ) {
            item(key = "hero") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(112.dp)
                            .graphicsLayer {
                                scaleX = trophyScale.value
                                scaleY = trophyScale.value
                            }
                            .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape),
                    ) {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(64.dp),
                        )
                    }
                    Spacer(Modifier.size(16.dp))
                    Text(
                        text = when (winners.size) {
                            0 -> "Game over"
                            1 -> "${winners.first().name} wins!"
                            else -> "It's a tie!"
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .semantics { heading() }
                            .testTag("WinnerTitle"),
                    )
                    Text(
                        text = when {
                            winners.size > 1 -> "${joinNames(winners.map { it.name })} share first place"
                            else -> "After ${state.round} ${if (state.round == 1) "round" else "rounds"}"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            itemsIndexed(state.ranking, key = { _, player -> player.id }) { _, player ->
                RankRow(player, Modifier.padding(horizontal = 16.dp))
            }
        }
        if (state.celebrate) {
            ConfettiBurst(
                colors = PlayerColors.lightFills + MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun RankRow(player: PlayerScoreUi, modifier: Modifier = Modifier) {
    val first = player.rank == 1
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (first) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (first) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                "#${player.rank}",
                style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                modifier = Modifier.width(40.dp),
            )
            PlayerAvatar(player.name, player.colorIndex, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                player.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(player.total.toString(), style = MaterialTheme.typography.headlineSmall.tabularNumbers())
        }
    }
}
