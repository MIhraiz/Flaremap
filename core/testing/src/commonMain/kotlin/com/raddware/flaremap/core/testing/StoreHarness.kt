package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.mvi.Store
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreFailure
import com.raddware.flaremap.core.mvi.StoreLogic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope

/**
 * A real [Store] for a feature test (ADR 0003, C32): it runs on a test dispatcher of [testScope]'s scheduler (TEST-02)
 * and ends with the test, and it records what the Store hands out. The test dispatches, advances the scheduler
 * (`advanceUntilIdle()`, `runCurrent()`) and asserts [state], [effects] and [failures]. The Store itself is not
 * exposed: a second collector of its effects would split them away from [effects].
 *
 * @param failFast on by default, so a test fails on a Reducer bug (the app never fails fast): a Reducer failure stops
 *   the Store and is rethrown, and `runTest` then fails the test with it. Off, the failure is only recorded in
 *   [failures].
 * @param startIntents dispatched in order when the Store is built (MVI-13).
 */
public class StoreHarness<S, I, P, E>(
    testScope: TestScope,
    initialState: S,
    logic: StoreLogic<S, I, P, E>,
    failFast: Boolean = true,
    startIntents: List<I> = emptyList(),
) {
    private val scope = CoroutineScope(
        SupervisorJob(testScope.backgroundScope.coroutineContext.job) + StandardTestDispatcher(testScope.testScheduler),
    )
    private val recordedFailures = mutableListOf<StoreFailure>()
    private val recordedEffects = mutableListOf<E>()

    private val store: Store<S, I, P, E> =
        Store(initialState, logic, StoreConfig(failFast) { recordedFailures += it }, scope, startIntents)

    init {
        // The one collector of the screen's effects (MVI-10); it starts with the Store, so none is missed.
        scope.launch { store.effects.collect { recordedEffects += it } }
    }

    /** The current State. */
    public val state: S get() = store.state.value

    /** Every effect delivered so far, oldest first. */
    public val effects: List<E> get() = recordedEffects.toList()

    /** Every failure the Store reported to `StoreConfig.onFailure` so far, oldest first. */
    public val failures: List<StoreFailure> get() = recordedFailures.toList()

    /** Dispatches [intent]; it runs when the scheduler is advanced. */
    public fun dispatch(intent: I) {
        store.dispatch(intent)
    }

    /** Ends the Store's scope, as leaving the back stack does (NAV-05). */
    public fun cancel() {
        scope.cancel()
    }
}
