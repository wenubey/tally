package com.wenubey.tally.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * A player's colour in the current theme. [fill] is used for avatars and the card accent;
 * [onFill] is the text drawn on top of it (≥ 4.5:1 contrast in both themes).
 */
@Immutable
data class PlayerColor(val name: String, val fill: Color, val onFill: Color)

private data class PlayerHue(val name: String, val light: Color, val dark: Color)

private val OnDarkFill = Color(0xFF14181A)

// Light fills are dark enough for white text; dark-theme fills are pastel with near-black text.
private val hues = listOf(
    PlayerHue("Red", Color(0xFFC62828), Color(0xFFFF8A80)),
    PlayerHue("Orange", Color(0xFFBF360C), Color(0xFFFFAB91)),
    PlayerHue("Amber", Color(0xFF8D5C00), Color(0xFFFFD180)),
    PlayerHue("Green", Color(0xFF2E7D32), Color(0xFFA5D6A7)),
    PlayerHue("Teal", Color(0xFF00796B), Color(0xFF80CBC4)),
    PlayerHue("Blue", Color(0xFF1565C0), Color(0xFF90CAF9)),
    PlayerHue("Purple", Color(0xFF6A1B9A), Color(0xFFCE93D8)),
    PlayerHue("Pink", Color(0xFFAD1457), Color(0xFFF48FB1)),
)

object PlayerColors {
    const val COUNT = 8

    /** Colour for [index] in the active theme; indexes wrap so stored values can never crash. */
    @Composable
    @ReadOnlyComposable
    fun of(index: Int): PlayerColor {
        val hue = hues[Math.floorMod(index, hues.size)]
        return if (LocalIsDarkTheme.current) {
            PlayerColor(hue.name, hue.dark, OnDarkFill)
        } else {
            PlayerColor(hue.name, hue.light, Color.White)
        }
    }

    /** Raw light-theme fills, for places outside composition such as the confetti palette. */
    val lightFills: List<Color> get() = hues.map { it.light }
}
