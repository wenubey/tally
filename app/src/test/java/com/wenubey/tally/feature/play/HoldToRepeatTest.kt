package com.wenubey.tally.feature.play

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class HoldToRepeatTest {

    @Test
    fun `repeats start gentle and speed up the longer the hold lasts`() {
        val delays = (0..60).map(::holdRepeatDelayMs)

        assertThat(delays.first()).isEqualTo(180L)
        assertThat(delays.last()).isEqualTo(35L)
        assertThat(delays).isInOrder(Comparator.reverseOrder<Long>())
    }

    @Test
    fun `a hold reaches a hundred points in a few seconds`() {
        val millisFor100 = HOLD_START_DELAY_MS + (0 until 99).sumOf(::holdRepeatDelayMs)

        assertThat(millisFor100).isAtMost(7_000L)
    }
}
