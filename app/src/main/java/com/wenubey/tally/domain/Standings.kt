package com.wenubey.tally.domain

import com.wenubey.tally.domain.model.Game
import com.wenubey.tally.domain.model.Player
import com.wenubey.tally.domain.model.WinCondition

/** A player's position on the scoreboard. */
data class Standing(
    val player: Player,
    val total: Int,
    /** Points scored in the game's current round (shown as "+12 this round"). */
    val currentRoundPoints: Int,
    /** Competition ranking: ties share a rank and the next rank is skipped (1, 1, 3). */
    val rank: Int,
    /** True for the player(s) in first place, but only once the scores are not all level. */
    val isLeader: Boolean,
)

/** Points per player for one round, used by the round history table. */
data class RoundRow(val round: Int, val pointsByPlayer: Map<Long, Int>)

fun Game.totals(): Map<Long, Int> {
    val sums = entries.groupBy { it.playerId }.mapValues { (_, list) -> list.sumOf { it.points } }
    return players.associate { it.id to (sums[it.id] ?: 0) }
}

/** Standings in seat order (not rank order), so the cards keep their place at the table. */
fun Game.standings(): List<Standing> {
    val totals = totals()
    val allLevel = totals.values.distinct().size <= 1
    return players.sortedBy { it.seat }.map { player ->
        val total = totals.getValue(player.id)
        val better = totals.values.count { other -> isBetter(other, total) }
        val rank = better + 1
        Standing(
            player = player,
            total = total,
            currentRoundPoints = entries
                .filter { it.playerId == player.id && it.round == currentRound }
                .sumOf { it.points },
            rank = rank,
            isLeader = rank == 1 && !allLevel,
        )
    }
}

/** Everyone sharing first place. Empty for a game without players. */
fun Game.winners(): List<Player> = standings().filter { it.rank == 1 }.map { it.player }

/**
 * True once any player's total has reached the target, which is the cue to offer finishing the game.
 * For LOWEST games the target works as a limit ("first to 100 loses"), so reaching it still ends the game.
 */
fun Game.isTargetReached(): Boolean {
    val target = targetScore ?: return false
    return totals().values.any { it >= target }
}

/** Every round from 1 up to the current one, including rounds where nobody has scored yet. */
fun Game.roundRows(): List<RoundRow> = (1..currentRound).map { round ->
    val inRound = entries.filter { it.round == round }
    RoundRow(
        round = round,
        pointsByPlayer = players.associate { player ->
            player.id to inRound.filter { it.playerId == player.id }.sumOf { it.points }
        },
    )
}

private fun Game.isBetter(score: Int, than: Int): Boolean = when (winCondition) {
    WinCondition.HIGHEST -> score > than
    WinCondition.LOWEST -> score < than
}
