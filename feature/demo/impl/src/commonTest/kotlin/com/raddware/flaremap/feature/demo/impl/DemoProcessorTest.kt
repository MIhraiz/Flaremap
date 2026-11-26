package com.raddware.flaremap.feature.demo.impl

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DemoProcessorTest {
    private val navigation = FakeDemoNavigation()
    private val processor = DemoProcessor(navigation)

    @Test
    fun openDetailOpensTheDetailOfThatItemAndEmitsNothing() = runTest {
        val outputs = processor.process(DemoIntent.OpenDetail(itemId = "7")).toList()

        assertEquals(emptyList(), outputs)
        assertEquals(listOf(FakeDemoNavigation.Call.OpenDetail(itemId = "7")), navigation.calls)
    }

    @Test
    fun backGoesBackAndEmitsNothing() = runTest {
        val outputs = processor.process(DemoIntent.Back).toList()

        assertEquals(emptyList(), outputs)
        assertEquals(listOf(FakeDemoNavigation.Call.Back), navigation.calls)
    }

    @Test
    fun nothingNavigatesUntilTheOutputIsCollected() = runTest {
        val outputs = processor.process(DemoIntent.Back)

        assertEquals(emptyList(), navigation.calls)
        assertEquals(emptyList(), outputs.toList())
        assertEquals(listOf(FakeDemoNavigation.Call.Back), navigation.calls)
    }
}
