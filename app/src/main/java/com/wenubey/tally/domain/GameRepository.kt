package com.wenubey.tally.domain

import com.wenubey.tally.domain.model.Game
import com.wenubey.tally.domain.model.NewPlayer
import com.wenubey.tally.domain.model.WinCondition
import kotlinx.coroutines.flow.Flow

interface GameRepository {
    /** All games, newest first. */
    fun observeGames(): Flow<List<Game>>

    fun observeGame(gameId: Long): Flow<Game?>

    /** Creates the game with its players in seat order and returns the new game's id. */
    suspend fun createGame(
        name: String,
        winCondition: WinCondition,
        targetScore: Int?,
        players: List<NewPlayer>,
    ): Long

    /** Adds [points] (may be negative) to a player in the game's current round. */
    suspend fun addPoints(gameId: Long, playerId: Long, points: Int)

    suspend fun nextRound(gameId: Long)

    /**
     * Reverts the most recent action: steps back a round if the current round is still empty,
     * otherwise removes the latest score entry. Returns false when there is nothing to undo.
     */
    suspend fun undo(gameId: Long): Boolean

    suspend fun finishGame(gameId: Long)

    suspend fun deleteGame(gameId: Long)

    /** Starts a fresh game with the same name, rules and players. Returns the new game's id. */
    suspend fun rematch(gameId: Long): Long
}
