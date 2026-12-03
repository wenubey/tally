package com.wenubey.tally.feature.play

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.wenubey.tally.data.Settings
import com.wenubey.tally.domain.model.NewPlayer
import com.wenubey.tally.domain.model.WinCondition
import com.wenubey.tally.testing.FakeGameRepository
import com.wenubey.tally.testing.FakeSettingsRepository
import com.wenubey.tally.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class PlayViewModelTest {

    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeGameRepository()

    private suspend fun newGame(target: Int? = null, condition: WinCondition = WinCondition.HIGHEST): Long =
        repository.createGame("Rummy", condition, target, listOf(NewPlayer("Alex", 0), NewPlayer("Sam", 5)))

    private fun viewModel(gameId: Long, settings: Settings = Settings()) =
        PlayViewModel(gameId, repository, FakeSettingsRepository(settings))

    /** Collects uiState until it has loaded and matches [predicate]. */
    private suspend fun PlayViewModel.stateWhere(predicate: (PlayUiState) -> Boolean): PlayUiState =
        uiState.first { !it.isLoading && predicate(it) }

    @Test
    fun `shows players in seat order with live totals`() = runTest {
        val vm = viewModel(newGame())
        assertThat(vm.stateWhere { true }.players.map { it.name }).containsExactly("Alex", "Sam").inOrder()

        vm.onAdjust(playerId = 1, points = 5)

        val state = vm.stateWhere { it.players.first().total == 5 }
        assertThat(state.players.first().isLeader).isTrue()
        assertThat(state.players.first().roundPoints).isEqualTo(5)
    }

    @Test
    fun `undo is only offered once something happened`() = runTest {
        val vm = viewModel(newGame())

        assertThat(vm.stateWhere { true }.canUndo).isFalse()
        vm.onNextRound()
        assertThat(vm.stateWhere { it.round == 2 }.canUndo).isTrue()
        vm.onUndo()
        assertThat(vm.stateWhere { it.round == 1 }.canUndo).isFalse()
    }

    @Test
    fun `undo removes the last points before stepping back a round`() = runTest {
        val vm = viewModel(newGame())
        vm.onAdjust(1, 3)
        vm.onNextRound()
        vm.onAdjust(2, 4)

        vm.onUndo()
        val afterFirst = vm.stateWhere { it.players[1].total == 0 }
        assertThat(afterFirst.round).isEqualTo(2)

        vm.onUndo()
        val afterSecond = vm.stateWhere { it.round == 1 }
        assertThat(afterSecond.players[0].total).isEqualTo(3)
    }

    @Test
    fun `round table has one row per round with points in seat order`() = runTest {
        val vm = viewModel(newGame())
        vm.onAdjust(1, 10)
        vm.onAdjust(2, 4)
        vm.onNextRound()
        vm.onAdjust(2, 6)

        val state = vm.stateWhere { it.round == 2 && it.players[1].total == 10 }

        assertThat(state.rounds).containsExactly(RoundRowUi(1, listOf(10, 4)), RoundRowUi(2, listOf(0, 6))).inOrder()
    }

    @Test
    fun `reaching the target names who reached it`() = runTest {
        val vm = viewModel(newGame(target = 20))
        vm.onAdjust(2, 25)

        assertThat(vm.stateWhere { it.targetReachedBy.isNotEmpty() }.targetReachedBy).containsExactly("Sam")
    }

    @Test
    fun `finishing locks the game, celebrates and lets the screen sleep`() = runTest {
        val vm = viewModel(newGame(), Settings(keepScreenOn = true))
        assertThat(vm.stateWhere { true }.keepScreenOn).isTrue()
        vm.onAdjust(1, 8)

        vm.onFinish()

        val state = vm.stateWhere { it.isFinished }
        assertThat(state.celebrate).isTrue()
        assertThat(state.keepScreenOn).isFalse()
        assertThat(state.canUndo).isFalse()
        assertThat(state.winners.map { it.name }).containsExactly("Alex")
    }

    @Test
    fun `keep screen on follows the setting`() = runTest {
        val vm = viewModel(newGame(), Settings(keepScreenOn = false))

        assertThat(vm.stateWhere { true }.keepScreenOn).isFalse()
    }

    @Test
    fun `lowest wins ranks the smaller total first in the final ranking`() = runTest {
        val vm = viewModel(newGame(condition = WinCondition.LOWEST))
        vm.onAdjust(1, 30)
        vm.onAdjust(2, 10)
        vm.onFinish()

        assertThat(vm.stateWhere { it.isFinished }.ranking.map { it.name }).containsExactly("Sam", "Alex").inOrder()
    }

    @Test
    fun `deleting emits Deleted`() = runTest {
        val vm = viewModel(newGame())
        vm.events.test {
            vm.onDelete()
            assertThat(awaitItem()).isEqualTo(PlayEvent.Deleted)
        }
        assertThat(repository.games.value).isEmpty()
    }

    @Test
    fun `rematch opens a new game with the same players and rules`() = runTest {
        val id = newGame(target = 50)
        val vm = viewModel(id)
        vm.events.test {
            vm.onRematch()
            val event = awaitItem() as PlayEvent.OpenGame
            val rematch = repository.games.value.single { it.id == event.gameId }
            assertThat(rematch.id).isNotEqualTo(id)
            assertThat(rematch.players.map { it.name }).containsExactly("Alex", "Sam").inOrder()
            assertThat(rematch.targetScore).isEqualTo(50)
        }
    }

    @Test
    fun `a missing game reports not found`() = runTest {
        assertThat(viewModel(gameId = 999).uiState.first { !it.isLoading }.notFound).isTrue()
    }
}
