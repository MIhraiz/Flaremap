package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.common.Outcome
import org.koin.core.annotation.Single

/** Where the proof slice's list gets its items; a sample until a real repository exists (plan, C34). */
internal interface DemoItemSource {
    suspend fun items(): Outcome<List<DemoItem>>
}

/** Three fixed sample items, the same ids as `feature:demodetail`'s sample details. */
@Single
internal class SampleDemoItemSource : DemoItemSource {
    override suspend fun items(): Outcome<List<DemoItem>> = Outcome.Success(SAMPLE_ITEMS)
}

private val SAMPLE_ITEMS = listOf(
    DemoItem(id = "1", title = "First sample"),
    DemoItem(id = "2", title = "Second sample"),
    DemoItem(id = "3", title = "Third sample"),
)
