package com.wenubey.tally.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.wenubey.tally.data.local.TallyDatabase
import com.wenubey.tally.domain.model.Game
import com.wenubey.tally.domain.model.NewPlayer
import com.wenubey.tally.domain.model.WinCondition
import com.wenubey.tally.domain.totals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class RoomGameRepositoryTest {

    private lateinit var database: TallyDatabase
    private lateinit var repository: RoomGameRepository
    private val clock = Clock.fixed(Instant.parse("2026-12-03T18:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TallyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomGameRepository(database, clock)
    }

    @After
    fun tearDown() = database.close()

    private suspend fun create(target: Int? = null) = repository.createGame(
        name = "Rummy",
        winCondition = WinCondition.HIGHEST,
        targetScore = target,
        players = listOf(NewPlayer("Alex", 0), NewPlayer("Sam", 5), NewPlayer("Kim", 3)),
    )

    private suspend fun load(id: Long): Game = repository.observeGame(id).first()!!

    @Test
    fun createGame_storesPlayersInSeatOrderAndStartsAtRoundOne() = runTest {
        val game = load(create(target = 300))

        assertThat(game.players.map { it.name }).containsExactly("Alex", "Sam", "Kim").inOrder()
        assertThat(game.players.map { it.seat }).containsExactly(0, 1, 2).inOrder()
        assertThat(game.currentRound).isEqualTo(1)
        assertThat(game.targetScore).isEqualTo(300)
        assertThat(game.createdAt).isEqualTo(clock.instant())
    }

    @Test
    fun addPoints_recordsInTheCurrentRoundAndIgnoresZero() = runTest {
        val id = create()
        val alex = load(id).players.first().id

        repository.addPoints(id, alex, 5)
        repository.nextRound(id)
        repository.addPoints(id, alex, -2)
        repository.addPoints(id, alex, 0)

        val game = load(id)
        assertThat(game.entries.map { it.round to it.points }).containsExactly(1 to 5, 2 to -2).inOrder()
        assertThat(game.totals()[alex]).isEqualTo(3)
    }

    @Test
    fun undo_removesLatestEntryThenStepsBackEmptyRounds() = runTest {
        val id = create()
        val (alex, sam) = load(id).players.map { it.id }
        repository.addPoints(id, alex, 4)
        repository.nextRound(id)
        repository.addPoints(id, sam, 6)
        repository.nextRound(id)

        assertThat(repository.undo(id)).isTrue() // round 3 was empty → back to round 2
        assertThat(load(id).currentRound).isEqualTo(2)

        assertThat(repository.undo(id)).isTrue() // removes Sam's 6
        assertThat(load(id).entries.map { it.points }).containsExactly(4)

        assertThat(repository.undo(id)).isTrue() // round 2 now empty → back to round 1
        assertThat(repository.undo(id)).isTrue() // removes Alex's 4
        assertThat(repository.undo(id)).isFalse() // nothing left
        assertThat(load(id).entries).isEmpty()
        assertThat(load(id).currentRound).isEqualTo(1)
    }

    @Test
    fun finishedGame_ignoresFurtherScoringAndUndo() = runTest {
        val id = create()
        val alex = load(id).players.first().id
        repository.addPoints(id, alex, 10)
        repository.finishGame(id)

        repository.addPoints(id, alex, 5)
        repository.nextRound(id)

        val game = load(id)
        assertThat(game.isFinished).isTrue()
        assertThat(game.totals()[alex]).isEqualTo(10)
        assertThat(game.currentRound).isEqualTo(1)
        assertThat(repository.undo(id)).isFalse()
    }

    @Test
    fun deleteGame_cascadesToPlayersAndEntries() = runTest {
        val id = create()
        repository.addPoints(id, load(id).players.first().id, 3)

        repository.deleteGame(id)

        assertThat(repository.observeGame(id).first()).isNull()
        assertThat(repository.observeGames().first()).isEmpty()
    }

    @Test
    fun rematch_copiesRulesAndPlayersIntoAFreshGame() = runTest {
        val id = create(target = 500)
        repository.addPoints(id, load(id).players.first().id, 40)
        repository.finishGame(id)

        val rematch = load(repository.rematch(id))

        assertThat(rematch.id).isNotEqualTo(id)
        assertThat(rematch.players.map { it.name }).containsExactly("Alex", "Sam", "Kim").inOrder()
        assertThat(rematch.targetScore).isEqualTo(500)
        assertThat(rematch.entries).isEmpty()
        assertThat(rematch.isFinished).isFalse()
    }

    @Test
    fun observeGames_listsNewestFirst() = runTest {
        val first = create()
        val second = create()

        assertThat(repository.observeGames().first().map { it.id }).containsExactly(second, first).inOrder()
    }

    @Test
    fun addPoints_mergeWithLatest_foldsIntoTheSamePlayersLatestEntry() = runTest {
        val id = create()
        val (alex, sam) = load(id).players.map { it.id }
        repository.addPoints(id, alex, 1)
        repository.addPoints(id, alex, 1) // separate tap
        repository.addPoints(id, alex, 1, mergeWithLatest = true)
        repository.addPoints(id, alex, 1, mergeWithLatest = true)
        repository.addPoints(id, sam, 1, mergeWithLatest = true) // other player → new entry

        assertThat(load(id).entries.map { it.playerId to it.points })
            .containsExactly(alex to 1, alex to 3, sam to 1).inOrder()
    }

    @Test
    fun addPoints_mergeBackToZero_removesTheEntry() = runTest {
        val id = create()
        val alex = load(id).players.first().id
        repository.addPoints(id, alex, 2)
        repository.addPoints(id, alex, -1, mergeWithLatest = true)
        repository.addPoints(id, alex, -1, mergeWithLatest = true)

        assertThat(load(id).entries).isEmpty()
    }

    @Test
    fun setRoundPoints_replacesClearsAndFillsCellsInPastRounds() = runTest {
        val id = create()
        val (alex, sam) = load(id).players.map { it.id }
        repository.addPoints(id, alex, 10)
        repository.addPoints(id, alex, 5)
        repository.nextRound(id)
        repository.addPoints(id, sam, 8)

        repository.setRoundPoints(id, alex, round = 1, points = 4)   // two entries collapse into one
        repository.setRoundPoints(id, sam, round = 1, points = -3)   // empty cell gets a value
        repository.setRoundPoints(id, sam, round = 2, points = 0)    // clears the current round's cell

        val game = load(id)
        assertThat(game.entries.map { Triple(it.playerId, it.round, it.points) })
            .containsExactly(Triple(alex, 1, 4), Triple(sam, 1, -3))
        assertThat(game.totals()).containsAtLeast(alex, 4, sam, -3)
        assertThat(game.currentRound).isEqualTo(2)
    }

    @Test
    fun setRoundPoints_ignoresFutureRoundsAndFinishedGames() = runTest {
        val id = create()
        val alex = load(id).players.first().id

        repository.setRoundPoints(id, alex, round = 2, points = 5) // round 2 hasn't started
        assertThat(load(id).entries).isEmpty()

        repository.addPoints(id, alex, 1)
        repository.finishGame(id)
        repository.setRoundPoints(id, alex, round = 1, points = 50)
        assertThat(load(id).entries.single().points).isEqualTo(1)
    }
}
