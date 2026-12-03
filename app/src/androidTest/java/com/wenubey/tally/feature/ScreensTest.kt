package com.wenubey.tally.feature

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.google.common.truth.Truth.assertThat
import com.wenubey.tally.core.designsystem.TallyTheme
import com.wenubey.tally.feature.games.GamesScreen
import com.wenubey.tally.feature.games.GamesUiState
import com.wenubey.tally.feature.newgame.NewGameScreen
import com.wenubey.tally.feature.newgame.NewGameUiState
import com.wenubey.tally.feature.play.PlayScreen
import com.wenubey.tally.feature.play.PlayUiState
import com.wenubey.tally.feature.play.PlayerScoreUi
import com.wenubey.tally.feature.play.RoundRowUi
import org.junit.Rule
import org.junit.Test

class ScreensTest {

    @get:Rule val compose = createComposeRule()

    private val alex = PlayerScoreUi(1, "Alex", 0, 12, 2, 1, true)
    private val sam = PlayerScoreUi(2, "Sam", 5, 7, 0, 2, false)
    private val playing = PlayUiState(isLoading = false, name = "Rummy", round = 2, players = listOf(alex, sam), canUndo = true)

    private fun setPlay(state: PlayUiState, onAdjust: (Long, Int) -> Unit = { _, _ -> }, onFinish: () -> Unit = {}) {
        compose.setContent {
            TallyTheme {
                PlayScreen(
                    state = state, onBack = {}, onAdjust = onAdjust, onNextRound = {}, onUndo = {},
                    onFinish = onFinish, onDelete = {}, onRematch = {},
                )
            }
        }
    }

    @Test
    fun games_emptyState_offersToStartAGame() {
        var started = false
        compose.setContent {
            TallyTheme {
                GamesScreen(GamesUiState(isLoading = false), onNewGame = { started = true }, onOpenGame = {}, onOpenSettings = {})
            }
        }

        compose.onNodeWithText("No games yet").assertIsDisplayed()
        compose.onNodeWithTag("StartFirstGame").performClick()

        assertThat(started).isTrue()
    }

    @Test
    fun newGame_enabledEmptyTarget_disablesStart() {
        compose.setContent {
            TallyTheme {
                NewGameScreen(
                    state = NewGameUiState(targetEnabled = true),
                    onClose = {}, onNameChange = {}, onPlayerNameChange = { _, _ -> }, onCyclePlayerColor = {},
                    onAddPlayer = {}, onRemovePlayer = {}, onWinConditionChange = {}, onTargetEnabledChange = {},
                    onTargetTextChange = {}, onStart = {},
                )
            }
        }

        compose.onNodeWithTag("StartGameButton").assertIsNotEnabled()
        compose.onNodeWithTag("RemovePlayer-1").assertIsNotEnabled()
    }

    @Test
    fun newGame_validState_startsAndReportsTyping() {
        var started = false
        var typed: Pair<Int, String>? = null
        compose.setContent {
            TallyTheme {
                NewGameScreen(
                    state = NewGameUiState(),
                    onClose = {}, onNameChange = {}, onPlayerNameChange = { key, name -> typed = key to name },
                    onCyclePlayerColor = {}, onAddPlayer = {}, onRemovePlayer = {}, onWinConditionChange = {},
                    onTargetEnabledChange = {}, onTargetTextChange = {}, onStart = { started = true },
                )
            }
        }

        compose.onNodeWithTag("PlayerName-1").performTextInput("Alex")
        compose.onNodeWithTag("StartGameButton").assertIsEnabled().performClick()

        assertThat(typed).isEqualTo(0 to "Alex")
        assertThat(started).isTrue()
    }

    @Test
    fun play_plusAndMinus_adjustByOne() {
        val calls = mutableListOf<Pair<Long, Int>>()
        setPlay(playing, onAdjust = { id, points -> calls += id to points })

        compose.onNodeWithTag("Plus-Alex").performClick()
        compose.onNodeWithTag("Minus-Sam").performClick()

        assertThat(calls).containsExactly(1L to 1, 2L to -1).inOrder()
    }

    @Test
    fun play_keypad_entersSignedPoints() {
        val calls = mutableListOf<Pair<Long, Int>>()
        setPlay(playing, onAdjust = { id, points -> calls += id to points })

        compose.onNodeWithTag("Total-Sam").performClick()
        compose.onNodeWithTag("KeypadConfirm").assertIsNotEnabled()
        compose.onNodeWithTag("Key-2").performClick()
        compose.onNodeWithTag("Key-5").performClick()
        compose.onNodeWithTag("Key-±").performClick()
        compose.onNodeWithTag("KeypadValue").assertTextEquals("−25")
        compose.onNodeWithTag("KeypadConfirm").performClick()

        assertThat(calls).containsExactly(2L to -25)
    }

    @Test
    fun play_targetReached_bannerFinishesGame() {
        var finished = false
        setPlay(playing.copy(targetScore = 10, targetReachedBy = listOf("Alex")), onFinish = { finished = true })

        compose.onNodeWithText("Alex reached 10").assertIsDisplayed()
        compose.onNodeWithTag("BannerFinish").performClick()

        assertThat(finished).isTrue()
    }

    @Test
    fun play_finishedGame_showsWinnerAndRematch() {
        setPlay(playing.copy(isFinished = true, canUndo = false))

        compose.onNodeWithTag("WinnerTitle").assertTextEquals("Alex wins!")
        compose.onNodeWithTag("RematchButton").assertIsDisplayed()
    }

    @Test
    fun play_roundsTab_showsEachRoundAndTotals() {
        setPlay(playing.copy(rounds = listOf(RoundRowUi(1, listOf(10, 7)), RoundRowUi(2, listOf(2, 0)))))

        compose.onNodeWithTag("TabRounds").performClick()

        compose.onNodeWithContentDescription("Round 1: Alex +10, Sam +7").assertIsDisplayed()
        compose.onNodeWithContentDescription("Round 2: Alex +2, Sam 0").assertIsDisplayed()
        compose.onNodeWithContentDescription("Totals: Alex 12, Sam 7").assertIsDisplayed()
    }
}
