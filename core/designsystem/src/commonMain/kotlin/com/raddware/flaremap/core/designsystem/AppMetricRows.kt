package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * The list of an editor's [AppMetricRow]s, one under the other. It lets a dragged row see the rows next to it, so it
 * moves past a row once half of that row is passed, whatever its height, and stays under the finger after the move.
 */
@Composable
public fun AppMetricRows(modifier: Modifier = Modifier, content: @Composable AppMetricRowsScope.() -> Unit) {
    val scope = remember { AppMetricRowsScope(RowPlaces()) }
    Column(modifier = modifier) { scope.content() }
}

/** Where the rows of one [AppMetricRows] go; its [AppMetricRow]s are drawn in it. */
@Stable
public class AppMetricRowsScope internal constructor(internal val places: RowPlaces)

/** One row's place in [RowPlaces], told apart by identity. */
internal class RowSlot

/** Where each row of one [AppMetricRows] is placed: its top and its height, in pixels. */
internal class RowPlaces {
    private val rows = mutableMapOf<RowSlot, Pair<Float, Int>>()

    fun place(row: RowSlot, top: Float, height: Int) {
        rows[row] = top to height
    }

    fun remove(row: RowSlot) {
        rows -= row
    }

    /** The height of the row placed next under [top], or `null` when there is none. */
    fun heightBelow(top: Float): Int? = rows.values.filter { it.first > top }.minByOrNull { it.first }?.second

    /** The height of the row placed next above [top], or `null` when there is none. */
    fun heightAbove(top: Float): Int? = rows.values.filter { it.first < top }.maxByOrNull { it.first }?.second
}
