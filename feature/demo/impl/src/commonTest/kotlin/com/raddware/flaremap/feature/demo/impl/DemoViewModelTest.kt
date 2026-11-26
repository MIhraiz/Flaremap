package com.raddware.flaremap.feature.demo.impl

import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DemoViewModelTest {
    private val navigation = FakeDemoNavigation()

    @Test
    fun anIntentReachesTheProcessorOnTheMainDispatcher() = runTest {
        val viewModel = DemoViewModel(DemoProcessor(navigation), TestAppDispatchers(testScheduler))

        viewModel.onIntent(DemoIntent.OpenDetail(itemId = "7"))

        assertEquals(emptyList(), navigation.calls)

        testScheduler.runCurrent()

        assertEquals(listOf(FakeDemoNavigation.Call.OpenDetail(itemId = "7")), navigation.calls)
    }

    @Test
    fun intentsArriveInTheOrderTheyWereSent() = runTest {
        val viewModel = DemoViewModel(DemoProcessor(navigation), TestAppDispatchers(testScheduler))

        viewModel.onIntent(DemoIntent.OpenDetail(itemId = "7"))
        viewModel.onIntent(DemoIntent.Back)
        testScheduler.runCurrent()

        assertEquals(
            listOf(FakeDemoNavigation.Call.OpenDetail(itemId = "7"), FakeDemoNavigation.Call.Back),
            navigation.calls,
        )
    }
}
