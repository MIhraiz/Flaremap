package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** The lowest severity value. */
public const val SEVERITY_MIN: Int = 0

/** The highest severity value. */
public const val SEVERITY_MAX: Int = 10

/**
 * The shape band of a severity value (`DESIGN_SYSTEM.md` section 3.4): 0 is band 0, then two values per
 * band up to band 5.
 */
public fun severityBand(value: Int): Int {
    require(value in SEVERITY_MIN..SEVERITY_MAX) { "Severity $value is outside $SEVERITY_MIN..$SEVERITY_MAX" }
    return if (value == SEVERITY_MIN) 0 else (value + 1) / 2
}

/**
 * The severity colours of one theme (section 3.4), one fill and one text colour per value. Text on a
 * fill is large text only.
 */
@Immutable
public data class SeverityColors(
    /** Indexed by value, 0 to 10. */
    val fills: List<Color>,
    /** Indexed by value, 0 to 10. */
    val onFills: List<Color>,
    /** The edge of a shape or heatmap cell whose fill has less than 3:1 contrast with its parent. */
    val stroke: Color,
) {
    init {
        require(fills.size == VALUE_COUNT && onFills.size == VALUE_COUNT) { "One colour per severity value" }
    }

    public fun fill(value: Int): Color = fills[index(value)]

    public fun onFill(value: Int): Color = onFills[index(value)]

    private fun index(value: Int): Int {
        require(value in SEVERITY_MIN..SEVERITY_MAX) { "Severity $value is outside $SEVERITY_MIN..$SEVERITY_MAX" }
        return value - SEVERITY_MIN
    }
}

private const val VALUE_COUNT = SEVERITY_MAX - SEVERITY_MIN + 1

private val LightText = Color(0xFF1D1B16)
private val LightTextOnDeep = Color(0xFFFFFFFF)
private val DarkText = Color(0xFFE9E3D7)
private val DarkTextOnBright = Color(0xFF14130F)

internal val LightSeverity = SeverityColors(
    fills = listOf(
        Color(0xFFE4DDCC),
        Color(0xFFF3D9A6),
        Color(0xFFF0C685),
        Color(0xFFEDB267),
        Color(0xFFE59855),
        Color(0xFFDB7F4B),
        Color(0xFFCB683C),
        Color(0xFFB9512F),
        Color(0xFF9B3D25),
        Color(0xFF7E2A1B),
        Color(0xFF5C1E15),
    ),
    onFills = List(7) { LightText } + List(4) { LightTextOnDeep },
    stroke = Color(0xFF90682C),
)

internal val DarkSeverity = SeverityColors(
    fills = listOf(
        Color(0xFF2B2822),
        Color(0xFF5A4A2A),
        Color(0xFF735A2E),
        Color(0xFF8F6A33),
        Color(0xFFAB7A3C),
        Color(0xFFC98A47),
        Color(0xFFDB9454),
        Color(0xFFEE9E63),
        Color(0xFFF7AA77),
        Color(0xFFFFB68A),
        Color(0xFFFFD4BB),
    ),
    onFills = List(4) { DarkText } + List(7) { DarkTextOnBright },
    stroke = Color(0xFFC98A47),
)
