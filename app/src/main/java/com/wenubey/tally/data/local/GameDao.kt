package com.wenubey.tally.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Transaction
    @Query("SELECT * FROM games ORDER BY createdAt DESC, id DESC")
    fun observeGames(): Flow<List<GameWithDetails>>

    @Transaction
    @Query("SELECT * FROM games WHERE id = :gameId")
    fun observeGame(gameId: Long): Flow<GameWithDetails?>

    @Transaction
    @Query("SELECT * FROM games WHERE id = :gameId")
    suspend fun getGame(gameId: Long): GameWithDetails?

    @Insert
    suspend fun insertGame(game: GameEntity): Long

    @Insert
    suspend fun insertPlayers(players: List<PlayerEntity>)

    @Insert
    suspend fun insertEntry(entry: ScoreEntryEntity)

    @Query("SELECT * FROM score_entries WHERE gameId = :gameId ORDER BY id DESC LIMIT 1")
    suspend fun latestEntry(gameId: Long): ScoreEntryEntity?

    @Query("DELETE FROM score_entries WHERE id = :entryId")
    suspend fun deleteEntry(entryId: Long)

    @Query("SELECT * FROM score_entries WHERE gameId = :gameId AND playerId = :playerId AND round = :round ORDER BY id")
    suspend fun entriesFor(gameId: Long, playerId: Long, round: Int): List<ScoreEntryEntity>

    @Query("UPDATE score_entries SET points = :points WHERE id = :entryId")
    suspend fun setEntryPoints(entryId: Long, points: Int)

    @Query("DELETE FROM score_entries WHERE id IN (:entryIds)")
    suspend fun deleteEntries(entryIds: List<Long>)

    @Query("UPDATE games SET currentRound = :round WHERE id = :gameId")
    suspend fun setCurrentRound(gameId: Long, round: Int)

    @Query("UPDATE games SET finishedAt = :finishedAt WHERE id = :gameId")
    suspend fun setFinishedAt(gameId: Long, finishedAt: Long?)

    @Query("DELETE FROM games WHERE id = :gameId")
    suspend fun deleteGame(gameId: Long)

    @Transaction
    suspend fun insertGameWithPlayers(game: GameEntity, players: List<PlayerEntity>): Long {
        val gameId = insertGame(game)
        insertPlayers(players.map { it.copy(gameId = gameId) })
        return gameId
    }
}
