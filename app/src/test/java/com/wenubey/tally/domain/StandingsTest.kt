package com.wenubey.tally.domain

import com.google.common.truth.Truth.assertThat
import com.wenubey.tally.domain.model.WinCondition
import com.wenubey.tally.testing.entry
import com.wenubey.tally.testing.game
import com.wenubey.tally.testing.player
import org.junit.Test

class StandingsTest {

    private val alex = player(1, "Alex")
    private val sam = player(2, "Sam")
    private val kim = player(3, "Kim")

    @Test
    fun `totals sum every entry and default to zero for players who have not scored`() {
        val g = game(alex, sam, kim, entries = listOf(entry(1, 5), entry(1, 7, round = 2), entry(2, -3)))

        assertThat(g.totals()).containsExactly(1L, 12, 2L, -3, 3L, 0)
    }

    @Test
    fun `highest wins ranks the biggest total first`() {
        val g = game(alex, sam, kim, entries = listOf(entry(1, 10), entry(2, 30), entry(3, 20)))

        val ranks = g.standings().associate { it.player.name to it.rank }

        assertThat(ranks).containsExactly("Alex", 3, "Sam", 1, "Kim", 2)
    }

    @Test
    fun `lowest wins ranks the smallest total first`() {
        val g = game(alex, sam, kim, winCondition = WinCondition.LOWEST, entries = listOf(entry(1, 10), entry(2, 30), entry(3, 20)))

        val ranks = g.standings().associate { it.player.name to it.rank }

        assertThat(ranks).containsExactly("Alex", 1, "Sam", 3, "Kim", 2)
    }

    @Test
    fun `ties share a rank and the next rank is skipped`() {
        val g = game(alex, sam, kim, entries = listOf(entry(1, 20), entry(2, 20), entry(3, 5)))

        assertThat(g.standings().map { it.rank }).containsExactly(1, 1, 3).inOrder()
    }

    @Test
    fun `nobody leads while all scores are level`() {
        val g = game(alex, sam, entries = listOf(entry(1, 4), entry(2, 4)))

        assertThat(g.standings().none { it.isLeader }).isTrue()
    }

    @Test
    fun `a new game has no leader`() {
        assertThat(game(alex, sam).standings().none { it.isLeader }).isTrue()
    }

    @Test
    fun `tied leaders are both marked as leading`() {
        val g = game(alex, sam, kim, entries = listOf(entry(1, 9), entry(2, 9), entry(3, 1)))

        assertThat(g.standings().filter { it.isLeader }.map { it.player.name }).containsExactly("Alex", "Sam")
    }

    @Test
    fun `standings keep seat order regardless of rank`() {
        val g = game(player(1, "Alex", seat = 2), player(2, "Sam", seat = 0), player(3, "Kim", seat = 1), entries = listOf(entry(1, 50)))

        assertThat(g.standings().map { it.player.name }).containsExactly("Sam", "Kim", "Alex").inOrder()
    }

    @Test
    fun `current round points only count the game's current round`() {
        val g = game(alex, sam, currentRound = 2, entries = listOf(entry(1, 10, round = 1), entry(1, 3, round = 2), entry(1, 2, round = 2)))

        assertThat(g.standings().first { it.player.id == 1L }.currentRoundPoints).isEqualTo(5)
    }

    @Test
    fun `winners returns everyone sharing first place`() {
        val g = game(alex, sam, kim, entries = listOf(entry(1, 7), entry(2, 7), entry(3, 2)))

        assertThat(g.winners().map { it.name }).containsExactly("Alex", "Sam")
    }

    @Test
    fun `target is reached once any total meets it`() {
        assertThat(game(alex, sam, targetScore = 100, entries = listOf(entry(1, 99))).isTargetReached()).isFalse()
        assertThat(game(alex, sam, targetScore = 100, entries = listOf(entry(1, 100))).isTargetReached()).isTrue()
    }

    @Test
    fun `target also ends lowest-wins games, as a limit`() {
        val g = game(alex, sam, winCondition = WinCondition.LOWEST, targetScore = 50, entries = listOf(entry(2, 55)))

        assertThat(g.isTargetReached()).isTrue()
        assertThat(g.winners().map { it.name }).containsExactly("Alex")
    }

    @Test
    fun `no target means it is never reached`() {
        assertThat(game(alex, entries = listOf(entry(1, 1_000_000))).isTargetReached()).isFalse()
    }

    @Test
    fun `round rows cover every round up to the current one, including empty rounds`() {
        val g = game(alex, sam, currentRound = 3, entries = listOf(entry(1, 4, round = 1), entry(2, 6, round = 1), entry(1, 1, round = 3)))

        val rows = g.roundRows()

        assertThat(rows.map { it.round }).containsExactly(1, 2, 3).inOrder()
        assertThat(rows[0].pointsByPlayer).containsExactly(1L, 4, 2L, 6)
        assertThat(rows[1].pointsByPlayer).containsExactly(1L, 0, 2L, 0)
        assertThat(rows[2].pointsByPlayer).containsExactly(1L, 1, 2L, 0)
    }
}
