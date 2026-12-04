package com.wenubey.tally.feature.play

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wenubey.tally.core.designsystem.TallyTheme
import com.wenubey.tally.domain.model.WinCondition
import com.wenubey.tally.feature.games.joinNames
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun PlayRoute(
    gameId: Long,
    onBack: () -> Unit,
    onOpenGame: (Long) -> Unit,
    viewModel: PlayViewModel = koinViewModel(key = "play-$gameId") { parametersOf(gameId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                PlayEvent.Deleted -> onBack()
                is PlayEvent.OpenGame -> onOpenGame(event.gameId)
            }
        }
    }
    LaunchedEffect(state.notFound) { if (state.notFound) onBack() }

    // Keep the display awake while a game is being played (a Settings toggle, on by default).
    val view = LocalView.current
    DisposableEffect(view, state.keepScreenOn) {
        view.keepScreenOn = state.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    PlayScreen(
        state = state,
        onBack = onBack,
        onAdjust = viewModel::onAdjust,
        onHoldStep = viewModel::onHoldStep,
        onSetRoundPoints = viewModel::onSetRoundPoints,
        onNextRound = viewModel::onNextRound,
        onUndo = viewModel::onUndo,
        onFinish = viewModel::onFinish,
        onDelete = viewModel::onDelete,
        onRematch = viewModel::onRematch,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayScreen(
    state: PlayUiState,
    onBack: () -> Unit,
    onAdjust: (playerId: Long, points: Int) -> Unit,
    onHoldStep: (playerId: Long, points: Int, first: Boolean) -> Unit,
    onSetRoundPoints: (playerId: Long, round: Int, points: Int) -> Unit,
    onNextRound: () -> Unit,
    onUndo: () -> Unit,
    onFinish: () -> Unit,
    onDelete: () -> Unit,
    onRematch: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var confirmFinish by rememberSaveable { mutableStateOf(false) }
    var keypadPlayerId by rememberSaveable { mutableStateOf<Long?>(null) }
    // The round-table cell being edited: player, round, and the points it held when opened.
    var editPlayerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editRound by rememberSaveable { mutableIntStateOf(0) }
    var editInitial by rememberSaveable { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current
    // Finishing from the Rounds tab jumps to Results, so the winner and the confetti are actually seen.
    LaunchedEffect(state.celebrate) {
        if (state.celebrate) tab = 0
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(state.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = subtitle(state),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("GameMenu")) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (!state.isFinished) {
                                DropdownMenuItem(
                                    text = { Text("Finish game") },
                                    leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                                    onClick = { menuOpen = false; confirmFinish = true },
                                    modifier = Modifier.testTag("MenuFinish"),
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Rematch") },
                                    leadingIcon = { Icon(Icons.Rounded.Replay, contentDescription = null) },
                                    onClick = { menuOpen = false; onRematch() },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Delete game") },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                                onClick = { menuOpen = false; confirmDelete = true },
                                modifier = Modifier.testTag("MenuDelete"),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!state.isLoading) {
                BottomActions(
                    state = state,
                    onUndo = onUndo,
                    onNextRound = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onNextRound()
                    },
                    onRematch = onRematch,
                    onDone = onBack,
                )
            }
        },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
        ) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text(if (state.isFinished) "Results" else "Scores") },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("TabScores"),
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text("Rounds") },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("TabRounds"),
                )
            }
            val listPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = padding.calculateBottomPadding() + 16.dp,
            )
            when {
                tab == 1 -> RoundsTable(
                    players = state.players,
                    rounds = state.rounds,
                    currentRound = state.round,
                    isFinished = state.isFinished,
                    onEditCell = { player, round, points ->
                        editPlayerId = player.id
                        editRound = round
                        editInitial = points
                    },
                    modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
                )
                state.isFinished -> ResultsView(
                    state = state,
                    contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 16.dp),
                )
                else -> LazyColumn(
                    contentPadding = listPadding,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("Scoreboard"),
                ) {
                    item(key = "target-banner") {
                        AnimatedVisibility(
                            visible = state.targetReachedBy.isNotEmpty(),
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            TargetReachedBanner(
                                names = state.targetReachedBy,
                                target = state.targetScore ?: 0,
                                onFinish = onFinish,
                            )
                        }
                    }
                    items(state.players, key = { it.id }) { player ->
                        ScoreCard(
                            player = player,
                            onAdjust = { points -> onAdjust(player.id, points) },
                            onHoldStep = { points, first -> onHoldStep(player.id, points, first) },
                            onOpenKeypad = { keypadPlayerId = player.id },
                        )
                    }
                }
            }
        }
    }

    state.players.firstOrNull { it.id == keypadPlayerId }?.let { player ->
        PointsSheet(
            player = player,
            onDismiss = { keypadPlayerId = null },
            onConfirm = { points ->
                onAdjust(player.id, points)
                keypadPlayerId = null
            },
        )
    }

    state.players.firstOrNull { it.id == editPlayerId }?.let { player ->
        PointsSheet(
            player = player,
            editRound = editRound,
            initialPoints = editInitial,
            onDismiss = { editPlayerId = null },
            onConfirm = { points ->
                onSetRoundPoints(player.id, editRound, points)
                editPlayerId = null
            },
        )
    }

    if (confirmFinish) {
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            icon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
            title = { Text("Finish this game?") },
            text = { Text("Scores will be locked and the winner announced.") },
            confirmButton = {
                TextButton(
                    onClick = { confirmFinish = false; onFinish() },
                    modifier = Modifier.testTag("ConfirmFinish"),
                ) { Text("Finish") }
            },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Keep playing") } },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
            title = { Text("Delete this game?") },
            text = { Text("“${state.name}” and all its scores will be removed. This can't be undone.") },
            confirmButton = {
                TextButton(
                    onClick = { confirmDelete = false; onDelete() },
                    modifier = Modifier.testTag("ConfirmDelete"),
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

private fun subtitle(state: PlayUiState): String {
    if (state.isFinished) return "Final results"
    val rule = if (state.winCondition == WinCondition.HIGHEST) "Highest wins" else "Lowest wins"
    val target = state.targetScore?.let { " · to $it" }.orEmpty()
    return "Round ${state.round} · $rule$target"
}

@Composable
private fun BottomActions(
    state: PlayUiState,
    onUndo: () -> Unit,
    onNextRound: () -> Unit,
    onRematch: () -> Unit,
    onDone: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 3.dp) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (state.isFinished) {
                OutlinedButton(onClick = onDone, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text("Done")
                }
                Button(
                    onClick = onRematch,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("RematchButton"),
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Rematch")
                }
            } else {
                OutlinedButton(
                    onClick = onUndo,
                    enabled = state.canUndo,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("UndoButton"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Undo")
                }
                FilledTonalButton(
                    onClick = onNextRound,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("NextRoundButton"),
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Next round")
                }
            }
        }
    }
}

@Composable
private fun TargetReachedBanner(names: List<String>, target: Int, onFinish: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("TargetBanner"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(
                "${joinNames(names)} reached $target",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onFinish,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onTertiaryContainer),
                modifier = Modifier.testTag("BannerFinish"),
            ) { Text("Finish game") }
        }
    }
}

@Preview
@Composable
private fun PlayScreenPreview() {
    TallyTheme {
        PlayScreen(
            state = PlayUiState(
                isLoading = false,
                name = "Rummy night",
                round = 3,
                targetScore = 100,
                players = listOf(
                    PlayerScoreUi(1, "Alex", 0, 104, 12, 1, true),
                    PlayerScoreUi(2, "Sam", 5, 87, 0, 2, false),
                    PlayerScoreUi(3, "Kim", 3, 60, -5, 3, false),
                ),
                canUndo = true,
                targetReachedBy = listOf("Alex"),
            ),
            onBack = {}, onAdjust = { _, _ -> }, onHoldStep = { _, _, _ -> }, onSetRoundPoints = { _, _, _ -> }, onNextRound = {}, onUndo = {},
            onFinish = {}, onDelete = {}, onRematch = {},
        )
    }
}
