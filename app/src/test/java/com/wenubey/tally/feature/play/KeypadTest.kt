package com.wenubey.tally.feature.play

import com.google.common.truth.Truth.assertThat
import com.wenubey.tally.core.designsystem.formatSigned
import com.wenubey.tally.core.designsystem.initialOf
import org.junit.Test

class KeypadTest {

    @Test
    fun `typing appends digits and drops leading zeros`() {
        assertThat(Keypad.type("", '0')).isEqualTo("")
        assertThat(Keypad.type("", '7')).isEqualTo("7")
        assertThat(Keypad.type("7", '0')).isEqualTo("70")
    }

    @Test
    fun `input stops at five digits`() {
        assertThat(Keypad.type("12345", '6')).isEqualTo("12345")
    }

    @Test
    fun `erase removes the last digit and is safe when empty`() {
        assertThat(Keypad.erase("120")).isEqualTo("12")
        assertThat(Keypad.erase("")).isEqualTo("")
    }

    @Test
    fun `value applies the sign`() {
        assertThat(Keypad.value("25", negative = false)).isEqualTo(25)
        assertThat(Keypad.value("25", negative = true)).isEqualTo(-25)
        assertThat(Keypad.value("", negative = true)).isEqualTo(0)
    }

    @Test
    fun `signed points use a true minus sign`() {
        assertThat(formatSigned(12)).isEqualTo("+12")
        assertThat(formatSigned(-3)).isEqualTo("−3")
        assertThat(formatSigned(0)).isEqualTo("0")
    }

    @Test
    fun `avatar initials use the first and last word`() {
        assertThat(initialOf("alex")).isEqualTo("A")
        assertThat(initialOf("Mert  Fatih Simsek")).isEqualTo("MS")
        assertThat(initialOf("Player 2")).isEqualTo("P2")
        assertThat(initialOf("   ")).isEqualTo("?")
    }
}
