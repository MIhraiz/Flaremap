package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * One illness accent of one theme (`DESIGN_SYSTEM.md` section 3.6). [color] is for graphics only; text
 * uses [onContainer] on [container].
 */
@Immutable
public data class AccentColors(val color: Color, val container: Color, val onContainer: Color)

/** The seven illness accents of one theme. An accent never appears without the illness name beside it. */
@Immutable
public data class IllnessAccents(
    val terracotta: AccentColors,
    val olive: AccentColors,
    val violet: AccentColors,
    val blue: AccentColors,
    val rose: AccentColors,
    val mustard: AccentColors,
    val seaGreen: AccentColors,
) {
    /** In the order of section 3.6. */
    val all: List<AccentColors> get() = listOf(terracotta, olive, violet, blue, rose, mustard, seaGreen)
}

internal val LightAccents = IllnessAccents(
    terracotta = AccentColors(Color(0xFFB4583E), Color(0xFFFFDBD1), Color(0xFF44180C)),
    olive = AccentColors(Color(0xFF6B7D2A), Color(0xFFE0E6BF), Color(0xFF202900)),
    violet = AccentColors(Color(0xFF7A5BB0), Color(0xFFEBDDFB), Color(0xFF2D1D47)),
    blue = AccentColors(Color(0xFF3F6FB5), Color(0xFFD7E3FC), Color(0xFF09264A)),
    rose = AccentColors(Color(0xFFB8527A), Color(0xFFFFD9E3), Color(0xFF421728)),
    // Owner, 2026-11-29: darkened from #A07612 (same hue) to reach 3:1 on surfaceDim.
    mustard = AccentColors(Color(0xFF9C7312), Color(0xFFF8DFB6), Color(0xFF332300)),
    seaGreen = AccentColors(Color(0xFF3E8068), Color(0xFFCBE9DA), Color(0xFF002C1F)),
)

internal val DarkAccents = IllnessAccents(
    terracotta = AccentColors(Color(0xFFF0A08A), Color(0xFF653527), Color(0xFFFFDBD1)),
    olive = AccentColors(Color(0xFFC9D56F), Color(0xFF3C4618), Color(0xFFE0E6BF)),
    violet = AccentColors(Color(0xFFC2A6F2), Color(0xFF4A3B63), Color(0xFFEBDDFB)),
    blue = AccentColors(Color(0xFF8FB5F0), Color(0xFF2D4365), Color(0xFFD7E3FC)),
    rose = AccentColors(Color(0xFFF0A3C0), Color(0xFF623444), Color(0xFFFFD9E3)),
    mustard = AccentColors(Color(0xFFE3C25C), Color(0xFF553E0A), Color(0xFFF8DFB6)),
    seaGreen = AccentColors(Color(0xFF8ED3B5), Color(0xFF154B39), Color(0xFFCBE9DA)),
)
