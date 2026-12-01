package com.raddware.flaremap.feature.demo.impl.sketch

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Gap 6 as the sketch shows it, one test per sentence of the plan (section 13). */
class SketchStoreTest {
    private val processor = Processor<String, Nothing, String> { effect -> flowOf(Output.Effect(effect)) }
    private val reducer = Reducer<Int, Nothing> { state, _ -> state }

    private fun TestScope.storeScope() =
        CoroutineScope(Job(backgroundScope.coroutineContext.job) + TestAppDispatchers(testScheduler).main)

    private fun TestScope.store(scope: CoroutineScope = storeScope()) = Store(0, processor, reducer, scope)

    @Test
    fun anEffectSentWhileNothingCollectsIsDeliveredLateWhenCollectionStarts() = runTest {
        val store = store()
        store.dispatch("undo")
        advanceUntilIdle()

        val received = mutableListOf<String>()
        foreground().launch { store.effects.collect { received += it } }
        advanceUntilIdle()

        assertEquals(listOf("undo"), received)
    }

    @Test
    fun anEffectStillInTheChannelIsNeverDeliveredOnceTheStoreIsRecreated() = runTest {
        val scope = storeScope()
        store(scope).dispatch("undo")
        advanceUntilIdle()
        scope.cancel()

        val recreated = store()
        val received = mutableListOf<String>()
        foreground().launch { recreated.effects.collect { received += it } }
        advanceUntilIdle()

        assertEquals(emptyList(), received)
    }

    @Test
    fun withTwoCollectorsEachEffectReachesOnlyOne() = runTest {
        val store = store()
        val first = mutableListOf<String>()
        val second = mutableListOf<String>()
        foreground().launch { store.effects.collect { first += it } }
        foreground().launch { store.effects.collect { second += it } }
        advanceUntilIdle()

        store.dispatch("undo")
        advanceUntilIdle()

        assertEquals(1, first.size + second.size)
    }
}

/** A scope that ends with the test but whose work `advanceUntilIdle` waits for, unlike `backgroundScope`'s. */
private fun TestScope.foreground(): CoroutineScope =
    CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + TestAppDispatchers(testScheduler).main)
