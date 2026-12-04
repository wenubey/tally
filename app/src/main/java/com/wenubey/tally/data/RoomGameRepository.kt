package com.wenubey.tally.data

import androidx.room.withTransaction
import com.wenubey.tally.data.local.GameDao
import com.wenubey.tally.data.local.GameEntity
import com.wenubey.tally.data.local.GameWithDetails
import com.wenubey.tally.data.local.PlayerEntity
import com.wenubey.tally.data.local.ScoreEntryEntity
import com.wenubey.tally.data.local.TallyDatabase
import com.wenubey.tally.domain.GameRepository
import com.wenubey.tally.domain.model.Game
import com.wenubey.tally.domain.model.NewPlayer
import com.wenubey.tally.domain.model.Player
import com.wenubey.tally.domain.model.ScoreEntry
import com.wenubey.tally.domain.model.WinCondition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant

class RoomGameRepository(
    private val database: TallyDatabase,
    private val clock: Clock,
) : GameRepository {

    private val dao: GameDao = database.gameDao()

    override fun observeGames(): Flow<List<Game>> =
        dao.observeGames().map { games -> games.map { it.toDomain() } }

    override fun observeGame(gameId: Long): Flow<Game?> =
        dao.observeGame(gameId).map { it?.toDomain() }

    override suspend fun createGame(
        name: String,
        winCondition: WinCondition,
        targetScore: Int?,
        players: List<NewPlayer>,
    ): Long = dao.insertGameWithPlayers(
        game = GameEntity(
            name = name,
            winCondition = winCondition.name,
            targetScore = targetScore,
            currentRound = 1,
            createdAt = clock.millis(),
            finishedAt = null,
        ),
        players = players.mapIndexed { seat, player ->
            PlayerEntity(gameId = 0, name = player.name, colorIndex = player.colorIndex, seat = seat)
        },
    )

    override suspend fun addPoints(gameId: Long, playerId: Long, points: Int, mergeWithLatest: Boolean) {
        if (points == 0) return
        database.withTransaction {
            val game = dao.getGame(gameId)?.game ?: return@withTransaction
            if (game.finishedAt != null) return@withTransaction
            val latest = if (mergeWithLatest) dao.latestEntry(gameId) else null
            if (latest != null && latest.playerId == playerId && latest.round == game.currentRound) {
                val merged = latest.points + points
                if (merged == 0) dao.deleteEntry(latest.id) else dao.setEntryPoints(latest.id, merged)
                return@withTransaction
            }
            dao.insertEntry(
                ScoreEntryEntity(
                    gameId = gameId,
                    playerId = playerId,
                    round = game.currentRound,
                    points = points,
                    createdAt = clock.millis(),
                ),
            )
        }
    }

    override suspend fun setRoundPoints(gameId: Long, playerId: Long, round: Int, points: Int) {
        database.withTransaction {
            val game = dao.getGame(gameId)?.game ?: return@withTransaction
            if (game.finishedAt != null || round !in 1..game.currentRound) return@withTransaction
            val existing = dao.entriesFor(gameId, playerId, round)
            when {
                points == 0 -> dao.deleteEntries(existing.map { it.id })
                existing.isEmpty() -> dao.insertEntry(
                    ScoreEntryEntity(
                        gameId = gameId,
                        playerId = playerId,
                        round = round,
                        points = points,
                        createdAt = clock.millis(),
                    ),
                )
                else -> {
                    // Collapse the cell into its oldest entry, so the edit doesn't jump to the top of the undo order.
                    dao.setEntryPoints(existing.first().id, points)
                    dao.deleteEntries(existing.drop(1).map { it.id })
                }
            }
        }
    }

    override suspend fun nextRound(gameId: Long) {
        database.withTransaction {
            val game = dao.getGame(gameId)?.game ?: return@withTransaction
            if (game.finishedAt != null) return@withTransaction
            dao.setCurrentRound(gameId, game.currentRound + 1)
        }
    }

    override suspend fun undo(gameId: Long): Boolean = database.withTransaction {
        val game = dao.getGame(gameId)?.game ?: return@withTransaction false
        if (game.finishedAt != null) return@withTransaction false
        val latest = dao.latestEntry(gameId)
        when {
            // The last thing that happened was "next round": the current round is still empty.
            game.currentRound > 1 && (latest == null || latest.round < game.currentRound) -> {
                dao.setCurrentRound(gameId, game.currentRound - 1)
                true
            }
            latest != null -> {
                dao.deleteEntry(latest.id)
                true
            }
            else -> false
        }
    }

    override suspend fun finishGame(gameId: Long) {
        dao.setFinishedAt(gameId, clock.millis())
    }

    override suspend fun deleteGame(gameId: Long) {
        dao.deleteGame(gameId)
    }

    override suspend fun rematch(gameId: Long): Long {
        val source = dao.getGame(gameId) ?: error("Game $gameId not found")
        return createGame(
            name = source.game.name,
            winCondition = WinCondition.valueOf(source.game.winCondition),
            targetScore = source.game.targetScore,
            players = source.players.sortedBy { it.seat }.map { NewPlayer(it.name, it.colorIndex) },
        )
    }
}

internal fun GameWithDetails.toDomain(): Game = Game(
    id = game.id,
    name = game.name,
    winCondition = WinCondition.valueOf(game.winCondition),
    targetScore = game.targetScore,
    currentRound = game.currentRound,
    createdAt = Instant.ofEpochMilli(game.createdAt),
    finishedAt = game.finishedAt?.let(Instant::ofEpochMilli),
    players = players.sortedBy { it.seat }.map { Player(it.id, it.name, it.colorIndex, it.seat) },
    entries = entries.sortedBy { it.id }.map { ScoreEntry(it.id, it.playerId, it.round, it.points) },
)
