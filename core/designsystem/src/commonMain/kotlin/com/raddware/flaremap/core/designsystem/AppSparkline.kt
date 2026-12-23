package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** The sparkline's line (`DESIGN_SYSTEM.md` section 11) and its heights at Default and at Compact density (S1270). */
internal val SparklineStroke = 2.5.dp
internal val SparklineHeight = 32.dp
internal val CompactSparklineHeight = 24.dp

/** The dashed baseline's line, dash and gap (S1271). */
private val BaselineStroke = 1.dp
private val BaselineDash = 4.dp

/**
 * A small line of values over time with no axes (`DESIGN_SYSTEM.md` section 11), such as an illness's last seven days.
 * The [values] stand evenly from the oldest at the left to the newest at the right in every language: time does not
 * mirror (section 12). A null value (or no number) is a gap that breaks the line; a value with a gap on both sides is a
 * dot. A value outside the [range] is drawn at its edge; the dashed `outlineVariant` baseline is the range's lowest
 * value. The line is 2.5dp with round joins and ends in [color], an illness's accent.
 *
 * A chart is never without text: [summary] is what a screen reader reads for it, worded by the caller (A11Y-03).
 * Material 3 has no chart, so it is drawn on a `Canvas`. It fills the width it is given.
 */
@Composable
public fun AppSparkline(
    values: List<Float?>,
    summary: String,
    color: Color,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Float> = SEVERITY_RANGE,
) {
    val baseline = AppTheme.colors.outlineVariant
    val height = if (AppTheme.density == AppDensity.Compact) CompactSparklineHeight else SparklineHeight
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = summary },
    ) {
        val stroke = SparklineStroke.toPx()
        // The line's centre stays a whole stroke in from the edges, so a dot and a round end are never cut.
        val left = stroke
        val width = size.width - stroke * 2
        val bottom = size.height - stroke
        val rise = size.height - stroke * 2
        val dash = BaselineDash.toPx()
        drawLine(
            color = baseline,
            start = Offset(0f, bottom),
            end = Offset(size.width, bottom),
            strokeWidth = BaselineStroke.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
        )
        val span = range.endInclusive - range.start
        val points = values.mapIndexed { index, value ->
            value?.takeUnless { it.isNaN() }?.let {
                val across = if (values.size > 1) index / (values.size - 1f) else HALF
                val up = if (span > 0f) ((it - range.start) / span).coerceIn(0f, 1f) else 0f
                Offset(left + width * across, bottom - rise * up)
            }
        }
        val line = Path()
        points.forEachIndexed { index, point ->
            if (point == null) return@forEachIndexed
            val before = points.getOrNull(index - 1)
            if (before == null) line.moveTo(point.x, point.y) else line.lineTo(point.x, point.y)
            if (before == null && points.getOrNull(index + 1) == null) drawCircle(color, stroke, point)
        }
        drawPath(line, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private const val HALF = 0.5f

/** The default range: a severity, 0 to 10. */
private val SEVERITY_RANGE = 0f..10f

/** The previews' weeks, oldest day first. */
private val GappedWeek = listOf(2f, 3f, null, 5f, null, 4f, 4f)
private val FullWeek = listOf(5f, 4f, 3f, 3f, 2f, 3f, 4f)

/** A week with a gap and a lone day, and a week with none, in every preview variant. */
@Preview
@Composable
private fun AppSparklinePreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val summary = currentDesignSystemStrings().sampleSparklineSummary
        Column {
            AppSparkline(GappedWeek, summary, AppTheme.accents.terracotta.color)
            AppSparkline(FullWeek, summary, AppTheme.accents.seaGreen.color)
        }
    }
}
