package com.raddware.flaremap.core.mvi

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Store on the ViewModel scope with the injected main dispatcher: it ends when the ViewModel is cleared. */
class StoreViewModelTest {
    private var processed = 0

    private val processor = Processor<Int, List<Int>, Int, String> { value, _ ->
        flow {
            processed++
            emit(Output.Partial(value))
            emit(Output.Effect("applied $value"))
        }
    }

    private class ListViewModel(
        logic: StoreLogic<List<Int>, Int, Int, String>,
        main: CoroutineDispatcher,
        startIntents: List<Int>,
    ) : StoreViewModel<List<Int>, Int, Int, String>(
        initialState = listOf(7),
        logic = logic,
        config = StoreConfig(failFast = false) {},
        main = main,
        startIntents = startIntents,
    )

    private fun TestScope.viewModelIn(store: ViewModelStore, startIntents: List<Int> = emptyList()): ListViewModel {
        val reducer = Reducer<List<Int>, Int> { state, value -> state + value }
        val logic = StoreLogic(processor, reducer, { IntentPolicy.Concurrent })
        val main = StandardTestDispatcher(testScheduler)
        val factory = viewModelFactory { initializer { ListViewModel(logic, main, startIntents) } }
        return ViewModelProvider.create(store, factory)[ListViewModel::class]
    }

    @Test
    fun startsFromItsSpecAndRunsTheStartIntentsOnTheMainDispatcher() = runTest {
        val viewModel = viewModelIn(ViewModelStore(), startIntents = listOf(1))

        assertEquals(listOf(7), viewModel.state.value)

        advanceUntilIdle()

        assertEquals(listOf(7, 1), viewModel.state.value)
    }

    @Test
    fun dispatchReducesAndHandsTheEffectToTheCollector() = runTest {
        val viewModel = viewModelIn(ViewModelStore())
        val effects = mutableListOf<String>()
        val collector =
            CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + StandardTestDispatcher(testScheduler))
        collector.launch { viewModel.effects.collect { effects += it } }

        viewModel.dispatch(2)
        advanceUntilIdle()

        assertEquals(listOf(7, 2), viewModel.state.value)
        assertEquals(listOf("applied 2"), effects)
    }

    @Test
    fun dispatchAfterTheViewModelIsClearedDoesNothing() = runTest {
        val store = ViewModelStore()
        val viewModel = viewModelIn(store)
        advanceUntilIdle()

        store.clear()
        viewModel.dispatch(2)
        advanceUntilIdle()

        assertEquals(0, processed)
        assertEquals(listOf(7), viewModel.state.value)
    }
}
