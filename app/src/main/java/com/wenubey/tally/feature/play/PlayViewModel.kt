package com.wenubey.tally.feature.play

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wenubey.tally.data.SettingsRepository
import com.wenubey.tally.domain.GameRepository
import com.wenubey.tally.domain.isTargetReached
import com.wenubey.tally.domain.model.Game
import com.wenubey.tally.domain.model.WinCondition
import com.wenubey.tally.domain.roundRows
import com.wenubey.tally.domain.standings
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class PlayerScoreUi(
    val id: Long,
    val name: String,
    val colorIndex: Int,
    val total: Int,
    val roundPoints: Int,
    val rank: Int,
    val isLeader: Boolean,
)

/** One row of the round table; [points] is in seat order, matching [PlayUiState.players]. */
data class RoundRowUi(val round: Int, val points: List<Int>)

data class PlayUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val name: String = "",
    val round: Int = 1,
    val winCondition: WinCondition = WinCondition.HIGHEST,
    val targetScore: Int? = null,
    /** Seat order. */
    val players: List<PlayerScoreUi> = emptyList(),
    val rounds: List<RoundRowUi> = emptyList(),
    val canUndo: Boolean = false,
    val isFinished: Boolean = false,
    /** Someone hit the target in a game that is still running: time to offer "Finish game". */
    val targetReachedBy: List<String> = emptyList(),
    /** True right after the user finished the game in this session, to play the celebration once. */
    val celebrate: Boolean = false,
    val keepScreenOn: Boolean = false,
) {
    /** Final standings, best first; ties keep seat order. */
    val ranking: List<PlayerScoreUi> get() = players.sortedBy { it.rank }
    val winners: List<PlayerScoreUi> get() = players.filter { it.rank == 1 }
}

sealed interface PlayEvent {
    data object Deleted : PlayEvent
    data class OpenGame(val gameId: Long) : PlayEvent
}

class PlayViewModel(
    private val gameId: Long,
    private val repository: GameRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val celebrate = MutableStateFlow(false)
    private val _events = Channel<PlayEvent>(Channel.BUFFERED)
    val events: Flow<PlayEvent> = _events.receiveAsFlow()

    val uiState: StateFlow<PlayUiState> = combine(
        repository.observeGame(gameId),
        settingsRepository.settings,
        celebrate,
    ) { game, settings, celebrate ->
        game?.toUiState(celebrate = celebrate, keepScreenOn = settings.keepScreenOn)
            ?: PlayUiState(isLoading = false, notFound = true)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayUiState())

    // Score writes go through one lock so rapid taps and held-button steps land in the order they were made.
    private val writes = Mutex()

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch { writes.withLock { block() } }
    }

    fun onAdjust(playerId: Long, points: Int) = write { repository.addPoints(gameId, playerId, points) }

    /** One step of a press-and-hold on +/−; every step after the [first] adds to the same entry. */
    fun onHoldStep(playerId: Long, points: Int, first: Boolean) =
        write { repository.addPoints(gameId, playerId, points, mergeWithLatest = !first) }

    /** Replaces a player's points in a past or current round (0 clears the cell). */
    fun onSetRoundPoints(playerId: Long, round: Int, points: Int) =
        write { repository.setRoundPoints(gameId, playerId, round, points) }

    fun onNextRound() {
        viewModelScope.launch { repository.nextRound(gameId) }
    }

    fun onUndo() = write { repository.undo(gameId) }

    fun onFinish() {
        viewModelScope.launch {
            repository.finishGame(gameId)
            celebrate.value = true
        }
    }

    fun onDelete() {
        viewModelScope.launch {
            repository.deleteGame(gameId)
            _events.send(PlayEvent.Deleted)
        }
    }

    fun onRematch() {
        viewModelScope.launch {
            val newId = repository.rematch(gameId)
            _events.send(PlayEvent.OpenGame(newId))
        }
    }

    private fun Game.toUiState(celebrate: Boolean, keepScreenOn: Boolean): PlayUiState {
        val standings = standings()
        val players = standings.map {
            PlayerScoreUi(
                id = it.player.id,
                name = it.player.name,
                colorIndex = it.player.colorIndex,
                total = it.total,
                roundPoints = it.currentRoundPoints,
                rank = it.rank,
                isLeader = it.isLeader,
            )
        }
        val target = targetScore
        return PlayUiState(
            isLoading = false,
            name = name,
            round = currentRound,
            winCondition = winCondition,
            targetScore = target,
            players = players,
            rounds = roundRows().map { row -> RoundRowUi(row.round, players.map { row.pointsByPlayer[it.id] ?: 0 }) },
            canUndo = !isFinished && (entries.isNotEmpty() || currentRound > 1),
            isFinished = isFinished,
            targetReachedBy = if (!isFinished && target != null && isTargetReached()) {
                players.filter { it.total >= target }.map { it.name }
            } else {
                emptyList()
            },
            celebrate = celebrate,
            keepScreenOn = keepScreenOn && !isFinished,
        )
    }
}
