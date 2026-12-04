package com.wenubey.tally.testing

import com.wenubey.tally.data.Settings
import com.wenubey.tally.data.SettingsRepository
import com.wenubey.tally.data.ThemeMode
import com.wenubey.tally.domain.GameRepository
import com.wenubey.tally.domain.model.Game
import com.wenubey.tally.domain.model.NewPlayer
import com.wenubey.tally.domain.model.Player
import com.wenubey.tally.domain.model.ScoreEntry
import com.wenubey.tally.domain.model.WinCondition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

val FixedClock: Clock = Clock.fixed(Instant.parse("2026-12-03T18:00:00Z"), ZoneOffset.UTC)

fun game(
    vararg players: Player,
    entries: List<ScoreEntry> = emptyList(),
    winCondition: WinCondition = WinCondition.HIGHEST,
    targetScore: Int? = null,
    currentRound: Int = 1,
    finishedAt: Instant? = null,
    id: Long = 1,
    name: String = "Test game",
) = Game(
    id = id,
    name = name,
    winCondition = winCondition,
    targetScore = targetScore,
    currentRound = currentRound,
    createdAt = FixedClock.instant(),
    finishedAt = finishedAt,
    players = players.toList(),
    entries = entries,
)

fun player(id: Long, name: String = "P$id", seat: Int = id.toInt() - 1, color: Int = 0) =
    Player(id = id, name = name, colorIndex = color, seat = seat)

private var entryIds = 1L
fun entry(playerId: Long, points: Int, round: Int = 1) = ScoreEntry(entryIds++, playerId, round, points)

/** In-memory GameRepository with the same rules as the Room implementation. */
class FakeGameRepository : GameRepository {
    val games = MutableStateFlow<List<Game>>(emptyList())
    private var nextGameId = 1L
    private var nextPlayerId = 1L
    private var nextEntryId = 1L

    override fun observeGames(): Flow<List<Game>> = games.map { list -> list.sortedByDescending { it.createdAt } }

    override fun observeGame(gameId: Long): Flow<Game?> = games.map { list -> list.firstOrNull { it.id == gameId } }

    override suspend fun createGame(
        name: String,
        winCondition: WinCondition,
        targetScore: Int?,
        players: List<NewPlayer>,
    ): Long {
        val id = nextGameId++
        val game = Game(
            id = id,
            name = name,
            winCondition = winCondition,
            targetScore = targetScore,
            currentRound = 1,
            createdAt = FixedClock.instant(),
            finishedAt = null,
            players = players.mapIndexed { seat, p -> Player(nextPlayerId++, p.name, p.colorIndex, seat) },
            entries = emptyList(),
        )
        games.update { it + game }
        return id
    }

    fun put(game: Game) = games.update { list -> list.filter { it.id != game.id } + game }

    private fun edit(gameId: Long, change: (Game) -> Game) =
        games.update { list -> list.map { if (it.id == gameId) change(it) else it } }

    override suspend fun addPoints(gameId: Long, playerId: Long, points: Int, mergeWithLatest: Boolean) = edit(gameId) {
        val latest = it.entries.maxByOrNull { e -> e.id }
        when {
            it.isFinished || points == 0 -> it
            mergeWithLatest && latest != null && latest.playerId == playerId && latest.round == it.currentRound -> {
                val merged = latest.points + points
                it.copy(entries = if (merged == 0) it.entries - latest else it.entries.map { e -> if (e == latest) e.copy(points = merged) else e })
            }
            else -> it.copy(entries = it.entries + ScoreEntry(nextEntryId++, playerId, it.currentRound, points))
        }
    }

    override suspend fun setRoundPoints(gameId: Long, playerId: Long, round: Int, points: Int) = edit(gameId) { game ->
        if (game.isFinished || round !in 1..game.currentRound) return@edit game
        val cell = game.entries.filter { it.playerId == playerId && it.round == round }.sortedBy { it.id }
        val others = game.entries - cell.toSet()
        game.copy(
            entries = when {
                points == 0 -> others
                cell.isEmpty() -> others + ScoreEntry(nextEntryId++, playerId, round, points)
                else -> others + cell.first().copy(points = points)
            }.sortedBy { it.id },
        )
    }

    override suspend fun nextRound(gameId: Long) = edit(gameId) {
        if (it.isFinished) it else it.copy(currentRound = it.currentRound + 1)
    }

    override suspend fun undo(gameId: Long): Boolean {
        var undone = false
        edit(gameId) { game ->
            val latest = game.entries.maxByOrNull { it.id }
            when {
                game.isFinished -> game
                game.currentRound > 1 && (latest == null || latest.round < game.currentRound) ->
                    game.copy(currentRound = game.currentRound - 1).also { undone = true }
                latest != null -> game.copy(entries = game.entries - latest).also { undone = true }
                else -> game
            }
        }
        return undone
    }

    override suspend fun finishGame(gameId: Long) = edit(gameId) { it.copy(finishedAt = FixedClock.instant()) }

    override suspend fun deleteGame(gameId: Long) = games.update { list -> list.filter { it.id != gameId } }

    override suspend fun rematch(gameId: Long): Long {
        val source = games.value.first { it.id == gameId }
        return createGame(source.name, source.winCondition, source.targetScore, source.players.map { NewPlayer(it.name, it.colorIndex) })
    }
}

class FakeSettingsRepository(initial: Settings = Settings()) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: Flow<Settings> = state
    override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }
    override suspend fun setKeepScreenOn(enabled: Boolean) = state.update { it.copy(keepScreenOn = enabled) }
}
