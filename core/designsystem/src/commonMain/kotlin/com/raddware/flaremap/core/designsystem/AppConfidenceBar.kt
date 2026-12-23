package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** A segment's size, the same at both densities (S1272). */
internal val ConfidenceSegmentWidth = 24.dp
internal val ConfidenceSegmentHeight = 8.dp

/** Test tag on a segment, in the unmerged tree; its number follows, from 0. */
internal const val CONFIDENCE_SEGMENT_TAG = "AppConfidenceBar.segment"

/** Test tag on the word, in the unmerged tree. */
internal const val CONFIDENCE_WORD_TAG = "AppConfidenceBar.word"

/**
 * The confidence bar (`DESIGN_SYSTEM.md` section 11): three segments, one, two or three of them filled in `secondary`
 * from the start and the rest `outlineVariant`, with the word Low, Medium or High beside them, so the level is never
 * colour alone (A11Y-04). A segment is Material's `LinearProgressIndicator`, full or empty (UI-17). The word moves
 * under the segments when there is no room beside them.
 *
 * It is read as one text, "Confidence medium" (A11Y-03); the words are the design system's own.
 */
@Composable
public fun AppConfidenceBar(confidence: AppConfidence, modifier: Modifier = Modifier) {
    val strings = currentDesignSystemStrings()
    val colors = AppTheme.colors
    val spoken = strings.confidenceSpoken(confidence)
    FlowRow(
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1)) {
            for (segment in 0..<AppConfidence.entries.size) {
                val filled = if (segment <= confidence.ordinal) 1f else 0f
                // The box gives the segment its size: the indicator's semantics bounds are taller than its line.
                Box(
                    Modifier
                        .testTag("$CONFIDENCE_SEGMENT_TAG$segment")
                        .size(ConfidenceSegmentWidth, ConfidenceSegmentHeight),
                    propagateMinConstraints = true,
                ) {
                    LinearProgressIndicator(
                        progress = { filled },
                        color = colors.secondary,
                        trackColor = colors.outlineVariant,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }
            }
        }
        AppText(
            text = strings.confidenceWord(confidence),
            modifier = Modifier.testTag(CONFIDENCE_WORD_TAG),
            style = AppTheme.typography.labelMedium,
        )
    }
}

/** The three levels, in every preview variant. */
@Preview
@Composable
private fun AppConfidenceBarPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            for (confidence in AppConfidence.entries) AppConfidenceBar(confidence)
        }
    }
}
