package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.koin.core.annotation.Single

/** Where the proof slice's list gets its items; a sample until a real repository exists (plan, C34). */
internal interface DemoItemSource {
    /**
     * The items, and the items again each time they change, as a repository's stream gives them (KT-06), so a removed
     * item leaves the list by itself (ADR 0010, L11).
     */
    fun items(): Flow<Outcome<List<DemoItem>>>
}

/**
 * Five fixed sample items, with the same ids, names and text as `feature:demodetail`'s sample details (REVIEW.md L1).
 * The names start with different letters for the rows' letter circles; Dune sample has no text, so its detail shows
 * the empty state.
 */
@Single
internal class SampleDemoItemSource : DemoItemSource {
    override fun items(): Flow<Outcome<List<DemoItem>>> = flowOf(Outcome.Success(SAMPLE_ITEMS))
}

private val SAMPLE_ITEMS = listOf(
    DemoItem(id = "1", title = "Amber sample", line = "A short line of sample text"),
    DemoItem(id = "2", title = "Birch sample", line = "Bark peels in thin white sheets"),
    DemoItem(id = "3", title = "Cedar sample", line = "A sharp, dry scent of wood"),
    DemoItem(id = "4", title = "Dune sample", line = null),
    DemoItem(id = "5", title = "Ember sample", line = "The last glow after a fire"),
)
