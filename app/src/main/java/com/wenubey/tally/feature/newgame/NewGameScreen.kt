package com.wenubey.tally.feature.newgame

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wenubey.tally.core.designsystem.PlayerAvatar
import com.wenubey.tally.core.designsystem.PlayerColors
import com.wenubey.tally.core.designsystem.TallyTheme
import com.wenubey.tally.domain.model.WinCondition
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NewGameRoute(
    onClose: () -> Unit,
    onCreated: (Long) -> Unit,
    viewModel: NewGameViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.created.collect(onCreated)
    }
    NewGameScreen(
        state = state,
        onClose = onClose,
        onNameChange = viewModel::onNameChange,
        onPlayerNameChange = viewModel::onPlayerNameChange,
        onCyclePlayerColor = viewModel::onCyclePlayerColor,
        onAddPlayer = viewModel::onAddPlayer,
        onRemovePlayer = viewModel::onRemovePlayer,
        onWinConditionChange = viewModel::onWinConditionChange,
        onTargetEnabledChange = viewModel::onTargetEnabledChange,
        onTargetTextChange = viewModel::onTargetTextChange,
        onStart = viewModel::onStart,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewGameScreen(
    state: NewGameUiState,
    onClose: () -> Unit,
    onNameChange: (String) -> Unit,
    onPlayerNameChange: (Int, String) -> Unit,
    onCyclePlayerColor: (Int) -> Unit,
    onAddPlayer: () -> Unit,
    onRemovePlayer: (Int) -> Unit,
    onWinConditionChange: (WinCondition) -> Unit,
    onTargetEnabledChange: (Boolean) -> Unit,
    onTargetTextChange: (String) -> Unit,
    onStart: () -> Unit,
) {
    // Focus the name field of a player the user just added, so they can type straight away.
    var focusKey by remember { mutableStateOf<Int?>(null) }
    var lastPlayerCount by remember { mutableIntStateOf(state.players.size) }
    LaunchedEffect(state.players.size) {
        if (state.players.size > lastPlayerCount) focusKey = state.players.last().key
        lastPlayerCount = state.players.size
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New game") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                },
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Button(
                    onClick = onStart,
                    enabled = state.canStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(16.dp)
                        .height(56.dp)
                        .testTag("StartGameButton"),
                ) {
                    Text("Start game", style = MaterialTheme.typography.titleMedium)
                }
            }
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "name") {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = { Text("Game name") },
                    placeholder = { Text("e.g. Rummy night") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("GameNameField"),
                )
            }

            item(key = "players-header") {
                SectionTitle("Players", trailing = "${state.players.size} of ${NewGameUiState.MAX_PLAYERS}")
            }
            items(state.players, key = { it.key }) { player ->
                val index = state.players.indexOf(player)
                PlayerRow(
                    player = player,
                    position = index + 1,
                    canRemove = state.canRemovePlayer,
                    requestFocus = player.key == focusKey,
                    onNameChange = { onPlayerNameChange(player.key, it) },
                    onCycleColor = { onCyclePlayerColor(player.key) },
                    onRemove = { onRemovePlayer(player.key) },
                    modifier = Modifier.animateItem(),
                )
            }
            if (state.canAddPlayer) {
                item(key = "add-player") {
                    TextButton(
                        onClick = onAddPlayer,
                        modifier = Modifier
                            .animateItem()
                            .testTag("AddPlayerButton"),
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add player")
                    }
                }
            }

            item(key = "scoring-header") { SectionTitle("Scoring") }
            item(key = "win-condition") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    WinCondition.entries.forEachIndexed { index, condition ->
                        SegmentedButton(
                            selected = state.winCondition == condition,
                            onClick = { onWinConditionChange(condition) },
                            shape = SegmentedButtonDefaults.itemShape(index, WinCondition.entries.size),
                            icon = {
                                Icon(
                                    if (condition == WinCondition.HIGHEST) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        ) {
                            Text(if (condition == WinCondition.HIGHEST) "Highest wins" else "Lowest wins")
                        }
                    }
                }
            }
            item(key = "target") {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = state.targetEnabled,
                                role = Role.Switch,
                                onValueChange = onTargetEnabledChange,
                            )
                            .padding(start = 4.dp, top = 12.dp, bottom = 12.dp)
                            .testTag("TargetSwitch"),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Target score", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (state.winCondition == WinCondition.HIGHEST) {
                                    "End the game when someone reaches it"
                                } else {
                                    "End the game when someone hits the limit"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Switch(checked = state.targetEnabled, onCheckedChange = null)
                    }
                    AnimatedVisibility(
                        visible = state.targetEnabled,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        OutlinedTextField(
                            value = state.targetText,
                            onValueChange = onTargetTextChange,
                            label = { Text("Target") },
                            placeholder = { Text("e.g. 500") },
                            singleLine = true,
                            isError = state.targetError != null,
                            supportingText = state.targetError?.let { { Text(it) } },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("TargetField"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, trailing: String? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (trailing != null) {
            Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PlayerRow(
    player: PlayerDraft,
    position: Int,
    canRemove: Boolean,
    requestFocus: Boolean,
    onNameChange: (String) -> Unit,
    onCycleColor: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(requestFocus) {
        if (requestFocus) focusRequester.requestFocus()
    }
    val placeholder = "Player $position"
    val colorName = PlayerColors.of(player.colorIndex).name
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        IconButton(
            onClick = onCycleColor,
            modifier = Modifier
                .size(56.dp)
                .semantics { contentDescription = "Change colour for ${player.name.ifBlank { placeholder }}, now $colorName" }
                .testTag("PlayerColor-$position"),
        ) {
            PlayerAvatar(name = player.name.ifBlank { "$position" }, colorIndex = player.colorIndex, size = 40.dp)
        }
        Spacer(Modifier.width(4.dp))
        OutlinedTextField(
            value = player.name,
            onValueChange = onNameChange,
            placeholder = { Text(placeholder) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .testTag("PlayerName-$position"),
        )
        IconButton(
            onClick = onRemove,
            enabled = canRemove,
            modifier = Modifier.testTag("RemovePlayer-$position"),
        ) {
            Icon(
                Icons.Rounded.RemoveCircleOutline,
                contentDescription = "Remove ${player.name.ifBlank { placeholder }}",
            )
        }
    }
}

@Preview
@Composable
private fun NewGamePreview() {
    TallyTheme {
        NewGameScreen(
            state = NewGameUiState(name = "Rummy night", targetEnabled = true, targetText = "500"),
            onClose = {}, onNameChange = {}, onPlayerNameChange = { _, _ -> }, onCyclePlayerColor = {},
            onAddPlayer = {}, onRemovePlayer = {}, onWinConditionChange = {}, onTargetEnabledChange = {},
            onTargetTextChange = {}, onStart = {},
        )
    }
}
