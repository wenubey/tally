package com.wenubey.tally.feature.play

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.wenubey.tally.core.designsystem.PlayerAvatar
import com.wenubey.tally.core.designsystem.formatSigned
import com.wenubey.tally.core.designsystem.tabularNumbers

private val RoundColumnWidth = 64.dp
private val MinPlayerColumnWidth = 68.dp

/**
 * Round-by-round history. Columns stretch to fill the screen and only scroll sideways
 * when there are too many players to fit. While the game runs, tapping a cell edits it.
 */
@Composable
fun RoundsTable(
    players: List<PlayerScoreUi>,
    rounds: List<RoundRowUi>,
    currentRound: Int,
    isFinished: Boolean,
    onEditCell: (player: PlayerScoreUi, round: Int, points: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val available = maxWidth - RoundColumnWidth - 32.dp
        val columnWidth = max(MinPlayerColumnWidth, available / players.size.coerceAtLeast(1))
        val tableWidth = RoundColumnWidth + columnWidth * players.size

        Box(
            Modifier
                .fillMaxSize()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Column(Modifier.width(tableWidth)) {
                if (!isFinished) {
                    Text(
                        "Tap a score to change it",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                HeaderRow(players, columnWidth)
                HorizontalDivider()
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("RoundsList"),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(rounds.asReversed(), key = { it.round }) { row ->
                        RoundRow(
                            row = row,
                            columnWidth = columnWidth,
                            highlighted = !isFinished && row.round == currentRound,
                            players = players,
                            onEditCell = if (isFinished) null else onEditCell,
                        )
                    }
                }
                HorizontalDivider()
                TotalsRow(players, columnWidth)
            }
        }
    }
}

@Composable
private fun HeaderRow(players: List<PlayerScoreUi>, columnWidth: Dp) {
    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.Bottom) {
        Text(
            "Round",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(RoundColumnWidth),
        )
        players.forEach { player ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(columnWidth),
            ) {
                PlayerAvatar(player.name, player.colorIndex, size = 32.dp)
                Text(
                    player.name,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun RoundRow(
    row: RoundRowUi,
    columnWidth: Dp,
    highlighted: Boolean,
    players: List<PlayerScoreUi>,
    onEditCell: ((PlayerScoreUi, Int, Int) -> Unit)?,
) {
    val description = "Round ${row.round}: " +
        players.zip(row.points).joinToString(", ") { (player, points) -> "${player.name} ${formatSigned(points)}" }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(
                if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent,
                RoundedCornerShape(12.dp),
            )
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        Text(
            row.round.toString(),
            style = MaterialTheme.typography.titleSmall.tabularNumbers(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .width(RoundColumnWidth)
                .padding(start = 12.dp),
        )
        players.zip(row.points).forEach { (player, points) ->
            val editable = onEditCell?.let { edit ->
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClickLabel = "Edit ${player.name}'s round ${row.round}") { edit(player, row.round, points) }
                    .testTag("Cell-${row.round}-${player.name}")
            } ?: Modifier
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(columnWidth)
                    .height(44.dp)
                    .then(editable),
            ) {
                Cell(
                    text = if (points == 0) "–" else formatSigned(points),
                    width = columnWidth,
                    style = MaterialTheme.typography.bodyLarge,
                    color = when {
                        points < 0 -> MaterialTheme.colorScheme.error
                        points == 0 -> MaterialTheme.colorScheme.outline
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}

@Composable
private fun TotalsRow(players: List<PlayerScoreUi>, columnWidth: Dp) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(56.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Totals: " + players.joinToString(", ") { "${it.name} ${it.total}" }
            },
    ) {
        Text("Total", style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(RoundColumnWidth))
        players.forEach { player ->
            Cell(
                text = player.total.toString(),
                width = columnWidth,
                style = MaterialTheme.typography.titleLarge,
                color = if (player.isLeader) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun Cell(text: String, width: Dp, style: TextStyle, color: Color) {
    Text(
        text = text,
        style = style.tabularNumbers(),
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier.width(width),
    )
}
