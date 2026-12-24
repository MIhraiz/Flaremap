package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

/** How many columns a tile of the [AppBentoGrid] takes. */
public enum class AppBentoSpan(internal val columns: Int) { Single(1), Double(2) }

/** The scope of an [AppBentoGrid]'s content, where its tiles are [AppBentoTile]s. */
public interface AppBentoGridScope

/**
 * One tile of the [AppBentoGrid], [span] columns wide. Its [content] is as wide and as high as the tile, and is read
 * whole before the next tile's (A11Y-03): without this a screen reader reads a row's tiles across, label, label, value,
 * value. An [AppCard] in a tile passes `readableWidth = false`, or it stops at 720dp.
 */
@Composable
public fun AppBentoGridScope.AppBentoTile(
    modifier: Modifier = Modifier,
    span: AppBentoSpan = AppBentoSpan.Single,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.layoutId(span).semantics { isTraversalGroup = true },
        propagateMinConstraints = true,
    ) {
        content()
    }
}

/** The least height of a row and the tile minimum width at Default and at Compact (`DESIGN_SYSTEM.md` 6.1). */
internal val BentoRowHeight = 168.dp
internal val CompactBentoRowHeight = 128.dp
internal val BentoTileMinWidth = 176.dp
internal val CompactBentoTileMinWidth = 144.dp

/** The widest the grid's content gets (`DESIGN_SYSTEM.md` section 10). */
internal val BentoMaxWidth = 1200.dp

/** From this font scale the columns are also limited by the tile minimum width (S1276). */
private const val LARGE_FONT_SCALE = 1.5f

private const val COLUMNS_COMPACT = 2
private const val COLUMNS_MEDIUM = 4
private const val COLUMNS_EXPANDED = 6

/**
 * How many columns the grid has: 2, 4 or 6 by the window's size (`DESIGN_SYSTEM.md` section 10). Below a font scale of
 * 1.5 that is the whole rule. From 1.5 it is at most as many tiles of [tileMinWidth] times the font scale as fit
 * [width] with [gap] between them, and at least one, so a phone at 200% text has one column (S1276; provisional, the
 * sources' minimum width and column counts do not fit each other at normal text).
 */
internal fun bentoColumns(windowSize: AppWindowSize, width: Dp, gap: Dp, tileMinWidth: Dp, fontScale: Float): Int {
    val byWindow = when (windowSize) {
        AppWindowSize.Compact -> COLUMNS_COMPACT
        AppWindowSize.Medium -> COLUMNS_MEDIUM
        AppWindowSize.Expanded, AppWindowSize.Large -> COLUMNS_EXPANDED
    }
    if (fontScale < LARGE_FONT_SCALE) return byWindow
    val fit = ((width + gap) / (tileMinWidth * fontScale + gap)).toInt()
    return fit.coerceIn(1, byWindow)
}

/**
 * The bento grid of Today (`DESIGN_SYSTEM.md` sections 6.1 and 10): tiles in 2, 4 or 6 equal columns by the window's
 * size, the card gap between them, each row at least 168dp high (128dp at Compact density) and as high as its tallest
 * tile, with every tile of the row as high as that (UI-15). Content is at most 1200dp wide and centred in a wider
 * place. Large text takes columns away ([bentoColumns]), down to one, where every tile has the whole width.
 *
 * Tiles are placed in the order given, from the start and mirrored in Arabic; a `Double` tile that does not fit the
 * rest of a row starts the next one, and in one column it is as wide as the others. The grid does not scroll and has no
 * margins: its caller does both, and leaves at least 4dp at the grid's edges for a clickable card's focus ring.
 *
 * Material 3 has no grid. Compose foundation has an experimental `Grid` with spans and intrinsic row heights, but no
 * row type that means "at least 168dp, else the content", so this is a small `Layout`. It asks each tile for its
 * intrinsic height, so a tile holds no lazy list and no `BoxWithConstraints` of its own.
 */
@Composable
public fun AppBentoGrid(modifier: Modifier = Modifier, content: @Composable AppBentoGridScope.() -> Unit) {
    val compact = AppTheme.density == AppDensity.Compact
    val rowHeight = if (compact) CompactBentoRowHeight else BentoRowHeight
    val tileMinWidth = if (compact) CompactBentoTileMinWidth else BentoTileMinWidth
    val gap = AppTheme.cardGap
    val windowSize = AppTheme.windowSize
    Layout(
        content = { BentoScope.content() },
        modifier = modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = BentoMaxWidth)
            .fillMaxWidth(),
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val columns = bentoColumns(windowSize, width.toDp(), gap, tileMinWidth, fontScale)
        val gapPx = gap.roundToPx()

        // A tile's left edge, counted from the start; the rounding goes into the widths, so the row fills exactly.
        fun edge(column: Int): Int = column * (width + gapPx) / columns

        val tiles = mutableListOf<PlacedTile>()
        var y = 0
        for (row in rowsOf(measurables, columns)) {
            val height = row.maxOf { max(rowHeight.roundToPx(), it.tile.maxIntrinsicHeight(it.width(::edge, gapPx))) }
            for (cell in row) {
                val tileWidth = cell.width(::edge, gapPx)
                val placeable = cell.tile.measure(Constraints.fixed(tileWidth, height))
                tiles += PlacedTile(placeable, edge(cell.column), y)
            }
            y += height + gapPx
        }
        layout(width, (y - gapPx).coerceAtLeast(0)) {
            for (tile in tiles) tile.placeable.placeRelative(tile.x, tile.y)
        }
    }
}

/** A tile and the columns it takes in its row. */
private class Cell(val tile: Measurable, val column: Int, val span: Int) {
    fun width(edge: (Int) -> Int, gap: Int): Int = (edge(column + span) - edge(column) - gap).coerceAtLeast(0)
}

private class PlacedTile(val placeable: Placeable, val x: Int, val y: Int)

private fun rowsOf(tiles: List<Measurable>, columns: Int): List<List<Cell>> {
    val rows = mutableListOf<MutableList<Cell>>()
    var next = columns
    for (tile in tiles) {
        val span = ((tile.layoutId as? AppBentoSpan) ?: AppBentoSpan.Single).columns.coerceAtMost(columns)
        if (next + span > columns) {
            rows += mutableListOf<Cell>()
            next = 0
        }
        rows.last() += Cell(tile, next, span)
        next += span
    }
    return rows
}

private object BentoScope : AppBentoGridScope

/** Today's first tiles: the ring, a tile to tap and a wide one, in every preview variant. */
@Preview
@Composable
private fun AppBentoGridPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        AppBentoGrid(Modifier.padding(AppTheme.spacing.x1)) {
            AppBentoTile {
                AppCard(readableWidth = false) {
                    AppText(strings.sampleRingLabel, style = AppTheme.typography.bodySmall)
                    AppTodayRing(PREVIEW_PROGRESS, PREVIEW_VALUE, strings.sampleRingSpoken)
                }
            }
            AppBentoTile {
                AppCard(onClick = {}, readableWidth = false) {
                    AppText(strings.sampleRowTitle, style = AppTheme.typography.titleMedium)
                    AppSparkline(PreviewWeek, strings.sampleSparklineSummary, AppTheme.accents.terracotta.color)
                }
            }
            AppBentoTile(span = AppBentoSpan.Double) {
                AppCard(onClick = {}, readableWidth = false) {
                    AppText(strings.sampleRowTitleSecond, style = AppTheme.typography.titleLarge)
                    AppText(strings.sampleRowLine, style = AppTheme.typography.bodySmall)
                    AppConfidenceBar(AppConfidence.Medium)
                }
            }
        }
    }
}

private const val PREVIEW_PROGRESS = 0.75f
private const val PREVIEW_VALUE = "3/4"
private val PreviewWeek = listOf(2f, 3f, null, 5f, 4f)
