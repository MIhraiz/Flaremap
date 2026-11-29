package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** The lowest sleep quality. */
public const val SLEEP_QUALITY_MIN: Int = 1

/** The highest sleep quality. */
public const val SLEEP_QUALITY_MAX: Int = 5

/** The sleep quality colours of one theme (`DESIGN_SYSTEM.md` section 3.5), one per quality, 1 to 5. */
@Immutable
public data class SleepColors(
    /** Indexed by quality - 1. */
    val fills: List<Color>,
    /** The outline of the moon glyph. */
    val stroke: Color,
) {
    init {
        require(fills.size == SLEEP_QUALITY_MAX - SLEEP_QUALITY_MIN + 1) { "One colour per sleep quality" }
    }

    public fun fill(quality: Int): Color {
        require(quality in SLEEP_QUALITY_MIN..SLEEP_QUALITY_MAX) {
            "Sleep quality $quality is outside $SLEEP_QUALITY_MIN..$SLEEP_QUALITY_MAX"
        }
        return fills[quality - SLEEP_QUALITY_MIN]
    }
}

internal val LightSleep = SleepColors(
    fills = listOf(
        Color(0xFFC5DCD8),
        Color(0xFF98BDB9),
        Color(0xFF6E9F9A),
        Color(0xFF4A837E),
        Color(0xFF2C6B66),
    ),
    stroke = Color(0xFF2C6B66),
)

internal val DarkSleep = SleepColors(
    fills = listOf(
        Color(0xFF3A4F4D),
        Color(0xFF4C6F6B),
        Color(0xFF5C8F8A),
        Color(0xFF6CB2AB),
        Color(0xFF7ED3C9),
    ),
    stroke = Color(0xFF7ED3C9),
)
