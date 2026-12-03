package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.common.Outcome
import org.koin.core.annotation.Single

/** Where the proof slice's detail gets an item; a sample until a real repository exists (plan, C34). */
internal interface DemoDetailSource {
    /** The detail of the item with [id], or `null` when there is none. */
    suspend fun detail(id: String): Outcome<DemoDetail?>
}

/**
 * The details of `feature:demo`'s five sample items, by the same ids, names and text (REVIEW.md L1). Dune sample's
 * text is blank, so its detail is to show the empty state (plan step 14).
 */
@Single
internal class SampleDemoDetailSource : DemoDetailSource {
    override suspend fun detail(id: String): Outcome<DemoDetail?> = Outcome.Success(SAMPLE_DETAILS[id])
}

private val SAMPLE_DETAILS = listOf(
    DemoDetail(id = "1", title = "Amber sample", note = "A short line of sample text"),
    DemoDetail(id = "2", title = "Birch sample", note = "Bark peels in thin white sheets"),
    DemoDetail(id = "3", title = "Cedar sample", note = "A sharp, dry scent of wood"),
    DemoDetail(id = "4", title = "Dune sample", note = ""),
    DemoDetail(id = "5", title = "Ember sample", note = "The last glow after a fire"),
).associateBy { it.id }
