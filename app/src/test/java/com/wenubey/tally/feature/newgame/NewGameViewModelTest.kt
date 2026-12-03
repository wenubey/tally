package com.wenubey.tally.feature.newgame

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.wenubey.tally.domain.model.WinCondition
import com.wenubey.tally.testing.FakeGameRepository
import com.wenubey.tally.testing.FixedClock
import com.wenubey.tally.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class NewGameViewModelTest {

    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeGameRepository()
    private val viewModel = NewGameViewModel(repository, FixedClock)

    @Test
    fun `starts with two players in different colours and can start straight away`() {
        val state = viewModel.uiState.value

        assertThat(state.players).hasSize(2)
        assertThat(state.players.map { it.colorIndex }.distinct()).hasSize(2)
        assertThat(state.canStart).isTrue()
    }

    @Test
    fun `players can be added up to eight, each with an unused colour`() {
        repeat(10) { viewModel.onAddPlayer() }

        val state = viewModel.uiState.value
        assertThat(state.players).hasSize(NewGameUiState.MAX_PLAYERS)
        assertThat(state.players.map { it.colorIndex }.toSet()).hasSize(NewGameUiState.MAX_PLAYERS)
        assertThat(state.canAddPlayer).isFalse()
    }

    @Test
    fun `cannot remove below two players`() {
        val first = viewModel.uiState.value.players.first()

        viewModel.onRemovePlayer(first.key)

        assertThat(viewModel.uiState.value.players).hasSize(2)
        assertThat(viewModel.uiState.value.canRemovePlayer).isFalse()
    }

    @Test
    fun `removing an added player drops exactly that player`() {
        viewModel.onAddPlayer()
        val added = viewModel.uiState.value.players.last()

        viewModel.onRemovePlayer(added.key)

        assertThat(viewModel.uiState.value.players.map { it.key }).doesNotContain(added.key)
    }

    @Test
    fun `cycling a colour skips colours other players already use`() {
        val (first, second) = viewModel.uiState.value.players

        repeat(8) {
            viewModel.onCyclePlayerColor(first.key)
            val colors = viewModel.uiState.value.players.map { it.colorIndex }
            assertThat(colors[0]).isNotEqualTo(colors[1])
        }
        assertThat(viewModel.uiState.value.players[1].colorIndex).isEqualTo(second.colorIndex)
    }

    @Test
    fun `names are capped at their maximum length`() {
        val key = viewModel.uiState.value.players.first().key

        viewModel.onNameChange("x".repeat(100))
        viewModel.onPlayerNameChange(key, "y".repeat(100))

        assertThat(viewModel.uiState.value.name).hasLength(NewGameUiState.MAX_GAME_NAME)
        assertThat(viewModel.uiState.value.players.first().name).hasLength(NewGameUiState.MAX_PLAYER_NAME)
    }

    @Test
    fun `an enabled but empty target blocks start without showing an error`() {
        viewModel.onTargetEnabledChange(true)

        val state = viewModel.uiState.value
        assertThat(state.canStart).isFalse()
        assertThat(state.targetError).isNull()
    }

    @Test
    fun `target text keeps digits only and a zero target is an error`() {
        viewModel.onTargetEnabledChange(true)
        viewModel.onTargetTextChange("0")
        assertThat(viewModel.uiState.value.targetError).isNotNull()

        viewModel.onTargetTextChange("5a0-0")
        assertThat(viewModel.uiState.value.targetText).isEqualTo("500")
        assertThat(viewModel.uiState.value.canStart).isTrue()
    }

    @Test
    fun `start fills blank names, saves the rules and emits the new game id`() = runTest {
        viewModel.onWinConditionChange(WinCondition.LOWEST)
        viewModel.onTargetEnabledChange(true)
        viewModel.onTargetTextChange("100")
        viewModel.onPlayerNameChange(viewModel.uiState.value.players.first().key, "  Alex ")

        viewModel.created.test {
            viewModel.onStart()
            val id = awaitItem()
            val saved = repository.games.value.single { it.id == id }
            assertThat(saved.name).isEqualTo("Game · Dec 3")
            assertThat(saved.players.map { it.name }).containsExactly("Alex", "Player 2").inOrder()
            assertThat(saved.winCondition).isEqualTo(WinCondition.LOWEST)
            assertThat(saved.targetScore).isEqualTo(100)
        }
    }

    @Test
    fun `a disabled target is not saved even if text was typed`() = runTest {
        viewModel.onTargetEnabledChange(true)
        viewModel.onTargetTextChange("100")
        viewModel.onTargetEnabledChange(false)

        viewModel.created.test {
            viewModel.onStart()
            val id = awaitItem()
            assertThat(repository.games.value.single { it.id == id }.targetScore).isNull()
        }
    }
}
