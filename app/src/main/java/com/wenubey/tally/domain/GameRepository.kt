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

    /**
     * Adds [points] (may be negative) to a player in the game's current round. With [mergeWithLatest],
     * the points fold into the game's latest entry when it belongs to the same player and round, so a
     * press-and-hold on +/− becomes a single entry (and a single undo step).
     */
    suspend fun addPoints(gameId: Long, playerId: Long, points: Int, mergeWithLatest: Boolean = false)

    /**
     * Sets a player's points for one round, replacing whatever was recorded there (0 clears it).
     * Works for any round up to the current one, so mistakes in earlier rounds can be fixed.
     * Ignored once the game is finished.
     */
    suspend fun setRoundPoints(gameId: Long, playerId: Long, round: Int, points: Int)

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
