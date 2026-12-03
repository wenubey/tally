package com.wenubey.tally.domain.model

import java.time.Instant

/** Which end of the scoreboard wins. */
enum class WinCondition { HIGHEST, LOWEST }

data class Player(
    val id: Long,
    val name: String,
    /** Index into the player palette (see core/designsystem/PlayerColors). */
    val colorIndex: Int,
    /** Seat order around the table; cards are always shown in this order so they never jump around. */
    val seat: Int,
)

/** One scoring action: [points] (may be negative) given to a player during [round]. */
data class ScoreEntry(
    val id: Long,
    val playerId: Long,
    val round: Int,
    val points: Int,
)

data class Game(
    val id: Long,
    val name: String,
    val winCondition: WinCondition,
    /** Optional score that ends the game once any player reaches it. */
    val targetScore: Int?,
    val currentRound: Int,
    val createdAt: Instant,
    val finishedAt: Instant?,
    val players: List<Player>,
    val entries: List<ScoreEntry>,
) {
    val isFinished: Boolean get() = finishedAt != null
}

/** Input for a player that is about to be created. */
data class NewPlayer(val name: String, val colorIndex: Int)
