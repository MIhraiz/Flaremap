package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** The ring's diameter and line at Default and at Compact density (S1267). */
internal val TodayRingSize = 96.dp
internal val CompactTodayRingSize = 80.dp
internal val TodayRingStroke = 8.dp
internal val CompactTodayRingStroke = 6.dp

/**
 * The Today ring (`DESIGN_SYSTEM.md` section 11): how much of the day's check-ins is done, with the [value] ("3/4") in
 * `headlineMedium` inside it. The [progress], from 0 to 1, is drawn clockwise from the top in `primary` over an
 * `outlineVariant` track with round caps; outside that range it stops at the ends, and no number is 0. It is
 * Material's `CircularProgressIndicator` (UI-17).
 *
 * It is read as [spokenValue] ("3 of 4 check-ins done") and nothing else (A11Y-03): with a progress range Android
 * would add a percentage in the device's language (L10N-01). The caller words both texts and keeps the value left to
 * right in Arabic. The arc grows to a new length on the spatial spring, and jumps to it with reduced motion (A11Y-06).
 * The ring grows with the font scale, so the value stays inside it (UI-15).
 *
 * In a narrower place it shrinks as a square, the value still centred. The value does not shrink with it, so a caller
 * does not give the ring less than 64dp times the font scale (at least 64dp): "3/4" fits there (S1267). Nothing stops
 * the ring from getting smaller than that, and the value may then wrap or run onto the line.
 */
@Composable
public fun AppTodayRing(progress: Float, value: String, spokenValue: String, modifier: Modifier = Modifier) {
    val compact = AppTheme.density == AppDensity.Compact
    val colors = AppTheme.colors
    val stroke = if (compact) CompactTodayRingStroke else TodayRingStroke
    val target = if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f)
    val shown by animateFloatAsState(target, AppTheme.motion.spatial(), label = "ring")
    val size = if (compact) CompactTodayRingSize else TodayRingSize
    val diameter = size * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Box(
        modifier = modifier.clearAndSetSemantics { contentDescription = spokenValue },
        contentAlignment = Alignment.Center,
    ) {
        // A square no wider than its place: a size alone is cut in width only, and the arc leaves the centre. The
        // two limits stand before the ratio so that the intrinsic height in a wide place stays the diameter.
        Box(
            modifier = Modifier.widthIn(max = diameter).heightIn(max = diameter).aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                progress = { shown },
                modifier = Modifier.fillMaxSize(),
                color = colors.primary,
                strokeWidth = stroke,
                trackColor = colors.outlineVariant,
                strokeCap = StrokeCap.Round,
                // Material adds a stroke to the gap for the round caps; taking it back leaves the track unbroken.
                gapSize = -stroke,
            )
            AppText(text = value, style = AppTheme.typography.headlineMedium)
        }
    }
}

/** Nothing done, three of four and all four, in every preview variant. */
@Preview
@Composable
private fun AppTodayRingPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val spoken = currentDesignSystemStrings().sampleRingSpoken
        Column {
            AppTodayRing(progress = 0f, value = "0/4", spokenValue = spoken)
            AppTodayRing(progress = 0.75f, value = "3/4", spokenValue = spoken)
            AppTodayRing(progress = 1f, value = "4/4", spokenValue = spoken)
        }
    }
}
