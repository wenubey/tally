package com.wenubey.tally.feature.games

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wenubey.tally.core.designsystem.EmptyState
import com.wenubey.tally.core.designsystem.PlayerAvatar
import com.wenubey.tally.core.designsystem.TallyTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GamesRoute(
    onNewGame: () -> Unit,
    onOpenGame: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: GamesViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GamesScreen(
        state = state,
        onNewGame = onNewGame,
        onOpenGame = onOpenGame,
        onOpenSettings = onOpenSettings,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesScreen(
    state: GamesUiState,
    onNewGame: () -> Unit,
    onOpenGame: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Tally") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            if (!state.isEmpty) {
                ExtendedFloatingActionButton(
                    onClick = onNewGame,
                    expanded = fabExpanded,
                    // The expandable FAB hides its text from accessibility; the icon carries the label.
                    icon = { Icon(Icons.Rounded.Add, contentDescription = "New game") },
                    text = { Text("New game") },
                    modifier = Modifier.testTag("NewGameFab"),
                )
            }
        },
    ) { padding ->
        when {
            state.isLoading -> Unit
            state.isEmpty -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    icon = Icons.Rounded.Casino,
                    title = "No games yet",
                    body = "Keep score for card games, board games, or anything else with points.",
                    action = {
                        Button(onClick = onNewGame, modifier = Modifier.testTag("StartFirstGame")) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Start a game")
                        }
                    },
                )
            }
            else -> LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (state.inProgress.isNotEmpty()) {
                    item(key = "header-live") { SectionHeader("In progress") }
                    items(state.inProgress, key = { it.id }) { game ->
                        GameCard(game, onClick = { onOpenGame(game.id) }, Modifier.animateItem())
                    }
                }
                if (state.finished.isNotEmpty()) {
                    item(key = "header-finished") {
                        SectionHeader("Finished", Modifier.padding(top = 12.dp))
                    }
                    items(state.finished, key = { it.id }) { game ->
                        GameCard(game, onClick = { onOpenGame(game.id) }, Modifier.animateItem())
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(horizontal = 4.dp)
            .semantics { heading() },
    )
}

@Composable
private fun GameCard(game: GameCardUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val container = if (game.isFinished) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = container),
        modifier = modifier
            .fillMaxWidth()
            .testTag("GameCard-${game.id}"),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = game.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Badge(game)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarStack(game.players, ring = container)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = game.headline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun Badge(game: GameCardUi) {
    Surface(
        shape = CircleShape,
        color = if (game.isFinished) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            if (game.isFinished) {
                Icon(
                    Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = game.badge,
                style = MaterialTheme.typography.labelMedium,
                color = if (game.isFinished) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
            )
        }
    }
}

/** Up to four overlapping avatars, then "+N". */
@Composable
private fun AvatarStack(players: List<AvatarUi>, ring: androidx.compose.ui.graphics.Color) {
    val shown = players.take(4)
    val extra = players.size - shown.size
    // Negative spacing overlaps the circles; a ring in the card colour keeps them visually separate.
    Row(
        horizontalArrangement = Arrangement.spacedBy((-8).dp),
        modifier = Modifier.semantics { contentDescription = "${players.size} players" },
    ) {
        shown.forEach { player ->
            PlayerAvatar(
                name = player.name,
                colorIndex = player.colorIndex,
                size = 32.dp,
                modifier = Modifier
                    .background(ring, CircleShape)
                    .padding(2.dp),
            )
        }
        if (extra > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(2.dp, ring),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("+$extra", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Preview
@Composable
private fun GamesScreenPreview() {
    TallyTheme {
        GamesScreen(
            state = GamesUiState(
                isLoading = false,
                inProgress = listOf(
                    GameCardUi(
                        1, "Rummy night",
                        listOf(AvatarUi("Alex", 0), AvatarUi("Sam", 5), AvatarUi("Kim", 3)),
                        "Alex leads with 42", "Round 4", false,
                    ),
                ),
                finished = listOf(
                    GameCardUi(2, "Uno", listOf(AvatarUi("Alex", 0), AvatarUi("Sam", 5)), "Winner: Sam", "2 Dec 2026", true),
                ),
            ),
            onNewGame = {}, onOpenGame = {}, onOpenSettings = {},
        )
    }
}
