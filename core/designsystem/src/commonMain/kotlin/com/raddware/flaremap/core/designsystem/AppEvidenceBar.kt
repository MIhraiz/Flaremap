package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** The evidence bar's height (`DESIGN_SYSTEM.md` section 11). */
internal val EvidenceBarHeight = 8.dp

/**
 * The evidence bar (`DESIGN_SYSTEM.md` section 11; design review 12-b8): an 8dp `secondary` bar on `outlineVariant`
 * that shows a [fraction] from 0 to 1, such as how often a worse day followed; outside that range it stops at the
 * ends, and no number is 0. It is a quantity, not time, so it fills from the start and mirrors in Arabic. It is
 * Material's `LinearProgressIndicator` with an unbroken track and no stop dot (UI-17), and fills the width it is given.
 *
 * A bar is never without text: it is read as [summary], which the caller words ("6 to 24 hours: a worse day followed 9
 * of 12 times"; A11Y-03), and nothing else: with a progress range Android would add a percentage in the device's
 * language (L10N-01).
 */
@Composable
public fun AppEvidenceBar(fraction: Float, summary: String, modifier: Modifier = Modifier) {
    val shown = if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(EvidenceBarHeight)
            .clearAndSetSemantics { contentDescription = summary },
        propagateMinConstraints = true,
    ) {
        LinearProgressIndicator(
            progress = { shown },
            color = AppTheme.colors.secondary,
            trackColor = AppTheme.colors.outlineVariant,
            strokeCap = StrokeCap.Round,
            // Material adds a stroke, the bar's height, to the gap for the round caps; this takes it back.
            gapSize = -EvidenceBarHeight,
            drawStopIndicator = {},
        )
    }
}

/** An empty, a part and a full bar, in every preview variant. */
@Preview
@Composable
private fun AppEvidenceBarPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val summary = currentDesignSystemStrings().sampleEvidenceSummary
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            for (fraction in SampleFractions) AppEvidenceBar(fraction, summary)
        }
    }
}

private val SampleFractions = listOf(0f, 0.75f, 1f)
