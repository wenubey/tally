package com.wenubey.tally.data

import com.google.common.truth.Truth.assertThat
import com.wenubey.tally.data.local.GameEntity
import com.wenubey.tally.data.local.GameWithDetails
import com.wenubey.tally.data.local.PlayerEntity
import com.wenubey.tally.data.local.ScoreEntryEntity
import com.wenubey.tally.domain.model.WinCondition
import org.junit.Test
import java.time.Instant

class RoomMappingTest {

    @Test
    fun `entities map to a domain game with players in seat order`() {
        val row = GameWithDetails(
            game = GameEntity(7, "Uno", "LOWEST", 100, 2, 1_000, 2_000),
            players = listOf(
                PlayerEntity(2, 7, "Sam", 5, seat = 1),
                PlayerEntity(1, 7, "Alex", 0, seat = 0),
            ),
            entries = listOf(
                ScoreEntryEntity(11, 7, 2, 2, 4, 1_500),
                ScoreEntryEntity(10, 7, 1, 1, -3, 1_400),
            ),
        )

        val game = row.toDomain()

        assertThat(game.winCondition).isEqualTo(WinCondition.LOWEST)
        assertThat(game.targetScore).isEqualTo(100)
        assertThat(game.createdAt).isEqualTo(Instant.ofEpochMilli(1_000))
        assertThat(game.isFinished).isTrue()
        assertThat(game.players.map { it.name }).containsExactly("Alex", "Sam").inOrder()
        assertThat(game.entries.map { it.id }).containsExactly(10L, 11L).inOrder()
    }
}
