package com.wenubey.tally.feature.games

import com.google.common.truth.Truth.assertThat
import com.wenubey.tally.testing.FakeGameRepository
import com.wenubey.tally.testing.FixedClock
import com.wenubey.tally.testing.MainDispatcherRule
import com.wenubey.tally.testing.entry
import com.wenubey.tally.testing.game
import com.wenubey.tally.testing.player
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class GamesViewModelTest {

    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeGameRepository()
    private val viewModel = GamesViewModel(repository, FixedClock)

    private suspend fun loaded() = viewModel.uiState.first { !it.isLoading }

    @Test
    fun `no games shows the empty state`() = runTest {
        assertThat(loaded().isEmpty).isTrue()
    }

    @Test
    fun `games are split into in progress and finished`() = runTest {
        repository.put(game(player(1), player(2), id = 1, name = "Live"))
        repository.put(game(player(3), player(4), id = 2, name = "Done", finishedAt = FixedClock.instant()))

        val state = loaded()

        assertThat(state.inProgress.map { it.name }).containsExactly("Live")
        assertThat(state.finished.map { it.name }).containsExactly("Done")
    }

    @Test
    fun `live card headline names the leader and the badge shows the round`() = runTest {
        repository.put(game(player(1, "Alex"), player(2, "Sam"), currentRound = 3, entries = listOf(entry(1, 42))))

        val card = loaded().inProgress.single()

        assertThat(card.headline).isEqualTo("Alex leads with 42")
        assertThat(card.badge).isEqualTo("Round 3")
    }

    @Test
    fun `live card says all level when nobody leads`() = runTest {
        repository.put(game(player(1, "Alex"), player(2, "Sam")))

        assertThat(loaded().inProgress.single().headline).isEqualTo("All level")
    }

    @Test
    fun `finished card names the winner or the tie`() = runTest {
        repository.put(game(player(1, "Alex"), player(2, "Sam"), id = 1, finishedAt = FixedClock.instant(), entries = listOf(entry(2, 9))))
        repository.put(
            game(
                player(3, "Kim", seat = 0), player(4, "Lee", seat = 1), id = 2, finishedAt = FixedClock.instant(),
                entries = listOf(entry(3, 5), entry(4, 5)),
            ),
        )

        val headlines = loaded().finished.associate { it.id to it.headline }

        assertThat(headlines).containsExactly(1L, "Winner: Sam", 2L, "Tie: Kim & Lee")
    }

    @Test
    fun `joinNames reads naturally`() {
        assertThat(joinNames(listOf("A"))).isEqualTo("A")
        assertThat(joinNames(listOf("A", "B"))).isEqualTo("A & B")
        assertThat(joinNames(listOf("A", "B", "C"))).isEqualTo("A, B & C")
    }
}
