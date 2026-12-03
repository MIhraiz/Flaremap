package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * The list's sample items (REVIEW.md L1): five ids with names of different first letters, each with its one line of
 * text but one. `SampleDemoDetailSourceTest` in `feature:demodetail` pins the same ids, names and text, because an
 * `impl` may not depend on another (MOD-01).
 */
class SampleDemoItemSourceTest {
    @Test
    fun holdsTheFiveSampleItemsInOrder() = runTest {
        val items = assertIs<Outcome.Success<List<DemoItem>>>(SampleDemoItemSource().items().single()).value

        assertEquals(listOf("1", "2", "3", "4", "5"), items.map { it.id })
        assertEquals(
            listOf("Amber sample", "Birch sample", "Cedar sample", "Dune sample", "Ember sample"),
            items.map { it.title },
        )
    }

    @Test
    fun eachItemHasItsOwnLineButDuneHasNoText() = runTest {
        val items = assertIs<Outcome.Success<List<DemoItem>>>(SampleDemoItemSource().items().single()).value
        val lines = items.associate { it.title to it.line }

        assertEquals(
            mapOf(
                "Amber sample" to "A short line of sample text",
                "Birch sample" to "Bark peels in thin white sheets",
                "Cedar sample" to "A sharp, dry scent of wood",
                "Dune sample" to null,
                "Ember sample" to "The last glow after a fire",
            ),
            lines,
        )
        assertNull(lines["Dune sample"])
    }
}
