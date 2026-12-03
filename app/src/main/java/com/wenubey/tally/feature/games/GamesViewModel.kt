package com.wenubey.tally.feature.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wenubey.tally.domain.GameRepository
import com.wenubey.tally.domain.model.Game
import com.wenubey.tally.domain.standings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

data class AvatarUi(val name: String, val colorIndex: Int)

data class GameCardUi(
    val id: Long,
    val name: String,
    val players: List<AvatarUi>,
    /** One-line status, e.g. "Alex leads with 42" or "Winner: Sam". */
    val headline: String,
    /** "Round 3" for live games, the finish date for finished ones. */
    val badge: String,
    val isFinished: Boolean,
)

data class GamesUiState(
    val isLoading: Boolean = true,
    val inProgress: List<GameCardUi> = emptyList(),
    val finished: List<GameCardUi> = emptyList(),
) {
    val isEmpty: Boolean get() = !isLoading && inProgress.isEmpty() && finished.isEmpty()
}

class GamesViewModel(
    repository: GameRepository,
    private val clock: Clock,
) : ViewModel() {

    private val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

    val uiState: StateFlow<GamesUiState> = repository.observeGames()
        .map { games ->
            val (finished, live) = games.partition { it.isFinished }
            GamesUiState(
                isLoading = false,
                inProgress = live.map { it.toCard() },
                finished = finished.sortedByDescending { it.finishedAt }.map { it.toCard() },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GamesUiState())

    private fun Game.toCard(): GameCardUi {
        val standings = standings()
        val leaders = standings.filter { it.isLeader }
        val headline = when {
            isFinished -> {
                val winners = standings.filter { it.rank == 1 }
                if (winners.size == 1) "Winner: ${winners.first().player.name}"
                else "Tie: ${joinNames(winners.map { it.player.name })}"
            }
            leaders.isEmpty() -> "All level"
            leaders.size == 1 -> "${leaders.first().player.name} leads with ${leaders.first().total}"
            else -> "${joinNames(leaders.map { it.player.name })} lead with ${leaders.first().total}"
        }
        val badge = if (isFinished) {
            finishedAt!!.atZone(clock.zone).toLocalDate().format(dateFormatter)
        } else {
            "Round $currentRound"
        }
        return GameCardUi(
            id = id,
            name = name,
            players = players.map { AvatarUi(it.name, it.colorIndex) },
            headline = headline,
            badge = badge,
            isFinished = isFinished,
        )
    }
}

/** "Alex", "Alex & Sam", "Alex, Sam & Kim". */
internal fun joinNames(names: List<String>): String = when (names.size) {
    0 -> ""
    1 -> names.first()
    else -> names.dropLast(1).joinToString(", ") + " & " + names.last()
}
