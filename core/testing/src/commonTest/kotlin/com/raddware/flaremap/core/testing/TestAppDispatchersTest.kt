package com.raddware.flaremap.core.testing

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals

class TestAppDispatchersTest {
    @Test
    fun allThreeDispatchersAreDistinct() {
        val dispatchers = TestAppDispatchers(TestCoroutineScheduler())

        val all: Set<CoroutineDispatcher> = setOf(dispatchers.main, dispatchers.default, dispatchers.io)

        assertEquals(3, all.size)
    }

    @Test
    fun workOnEveryDispatcherWaitsForTheSharedScheduler() = runTest {
        val dispatchers = TestAppDispatchers(testScheduler)
        val ran = mutableListOf<String>()

        launch(dispatchers.main) { ran += "main" }
        launch(dispatchers.default) { ran += "default" }
        launch(dispatchers.io) { ran += "io" }
        assertEquals(emptyList(), ran)

        testScheduler.advanceUntilIdle()

        assertEquals(listOf("main", "default", "io"), ran)
    }

    @Test
    fun virtualTimeAdvancesAcrossDispatchersWithoutRealDelay() = runTest {
        val dispatchers = TestAppDispatchers(testScheduler)
        var finished = false

        launch(dispatchers.main) {
            withContext(dispatchers.io) { delay(DELAY_MILLIS) }
            finished = true
        }
        testScheduler.runCurrent()
        assertEquals(false, finished)

        testScheduler.advanceUntilIdle()

        assertEquals(true, finished)
    }

    private companion object {
        const val DELAY_MILLIS = 5_000L
    }
}
