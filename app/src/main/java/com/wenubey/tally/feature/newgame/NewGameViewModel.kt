package com.wenubey.tally.feature.newgame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wenubey.tally.core.designsystem.PlayerColors
import com.wenubey.tally.domain.GameRepository
import com.wenubey.tally.domain.model.NewPlayer
import com.wenubey.tally.domain.model.WinCondition
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** [key] is a stable id for list keys and focus; it is never persisted. */
data class PlayerDraft(val key: Int, val name: String, val colorIndex: Int)

data class NewGameUiState(
    val name: String = "",
    val players: List<PlayerDraft> = listOf(PlayerDraft(0, "", 0), PlayerDraft(1, "", 5)),
    val winCondition: WinCondition = WinCondition.HIGHEST,
    val targetEnabled: Boolean = false,
    val targetText: String = "",
    val isSaving: Boolean = false,
) {
    val target: Int? get() = targetText.toIntOrNull()?.takeIf { it in 1..MAX_TARGET }

    /** Only complain once the user has typed something; an empty field just disables Start. */
    val targetError: String?
        get() = if (targetEnabled && targetText.isNotEmpty() && target == null) {
            "Enter a number from 1 to 99999"
        } else {
            null
        }

    val canAddPlayer: Boolean get() = players.size < MAX_PLAYERS
    val canRemovePlayer: Boolean get() = players.size > MIN_PLAYERS
    val canStart: Boolean
        get() = !isSaving && players.size >= MIN_PLAYERS && (!targetEnabled || target != null)

    companion object {
        const val MIN_PLAYERS = 2
        const val MAX_PLAYERS = 8
        const val MAX_TARGET = 99_999
        const val MAX_GAME_NAME = 40
        const val MAX_PLAYER_NAME = 20
    }
}

class NewGameViewModel(
    private val repository: GameRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NewGameUiState())
    val uiState: StateFlow<NewGameUiState> = _uiState.asStateFlow()

    private val _created = Channel<Long>(Channel.BUFFERED)
    /** Emits the new game's id once it has been saved. */
    val created: Flow<Long> = _created.receiveAsFlow()

    private var nextKey = 2

    fun onNameChange(name: String) {
        _uiState.update { it.copy(name = name.take(NewGameUiState.MAX_GAME_NAME)) }
    }

    fun onPlayerNameChange(key: Int, name: String) {
        _uiState.update { state ->
            state.copy(
                players = state.players.map {
                    if (it.key == key) it.copy(name = name.take(NewGameUiState.MAX_PLAYER_NAME)) else it
                },
            )
        }
    }

    /** Moves the player to the next colour nobody else is using (or simply the next one if all are taken). */
    fun onCyclePlayerColor(key: Int) {
        _uiState.update { state ->
            val player = state.players.first { it.key == key }
            val taken = state.players.filter { it.key != key }.map { it.colorIndex }.toSet()
            val next = (1..PlayerColors.COUNT)
                .map { (player.colorIndex + it) % PlayerColors.COUNT }
                .firstOrNull { it !in taken }
                ?: ((player.colorIndex + 1) % PlayerColors.COUNT)
            state.copy(players = state.players.map { if (it.key == key) it.copy(colorIndex = next) else it })
        }
    }

    fun onAddPlayer() {
        _uiState.update { state ->
            if (!state.canAddPlayer) return@update state
            val taken = state.players.map { it.colorIndex }.toSet()
            val color = SPREAD_ORDER.firstOrNull { it !in taken } ?: 0
            state.copy(players = state.players + PlayerDraft(nextKey++, "", color))
        }
    }

    fun onRemovePlayer(key: Int) {
        _uiState.update { state ->
            if (!state.canRemovePlayer) state else state.copy(players = state.players.filter { it.key != key })
        }
    }

    fun onWinConditionChange(condition: WinCondition) {
        _uiState.update { it.copy(winCondition = condition) }
    }

    fun onTargetEnabledChange(enabled: Boolean) {
        _uiState.update { it.copy(targetEnabled = enabled) }
    }

    fun onTargetTextChange(text: String) {
        _uiState.update { it.copy(targetText = text.filter(Char::isDigit).take(5)) }
    }

    fun onStart() {
        val state = _uiState.value
        if (!state.canStart) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val gameName = state.name.trim().ifEmpty {
                "Game · " + LocalDate.now(clock).format(DateTimeFormatter.ofPattern("MMM d"))
            }
            val id = repository.createGame(
                name = gameName,
                winCondition = state.winCondition,
                targetScore = if (state.targetEnabled) state.target else null,
                players = state.players.mapIndexed { index, draft ->
                    NewPlayer(name = draft.name.trim().ifEmpty { "Player ${index + 1}" }, colorIndex = draft.colorIndex)
                },
            )
            _created.send(id)
        }
    }

    private companion object {
        /** New players get colours in an order that keeps neighbours easy to tell apart. */
        val SPREAD_ORDER = listOf(0, 5, 3, 1, 6, 4, 2, 7)
    }
}
