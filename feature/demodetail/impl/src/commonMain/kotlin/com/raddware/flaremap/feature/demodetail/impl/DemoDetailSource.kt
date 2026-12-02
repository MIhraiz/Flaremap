package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.common.Outcome
import org.koin.core.annotation.Single

/** Where the proof slice's detail gets an item; a sample until a real repository exists (plan, C34). */
internal interface DemoDetailSource {
    /** The detail of the item with [id], or `null` when there is none. */
    suspend fun detail(id: String): Outcome<DemoDetail?>
}

/** The details of `feature:demo`'s three sample items, by the same ids. */
@Single
internal class SampleDemoDetailSource : DemoDetailSource {
    override suspend fun detail(id: String): Outcome<DemoDetail?> = Outcome.Success(SAMPLE_DETAILS[id])
}

private val SAMPLE_DETAILS = listOf(
    DemoDetail(id = "1", title = "First sample", note = "The first of three sample items."),
    DemoDetail(id = "2", title = "Second sample", note = "The second of three sample items."),
    DemoDetail(id = "3", title = "Third sample", note = "The third of three sample items."),
).associateBy { it.id }
