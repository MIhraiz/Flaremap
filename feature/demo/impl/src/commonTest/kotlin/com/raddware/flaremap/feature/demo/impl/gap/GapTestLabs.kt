package com.raddware.flaremap.feature.demo.impl.gap

import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/**
 * A lab whose Store runs on the test's main dispatcher and whose application scope runs on its io dispatcher, so the
 * test controls virtual time (TEST-02). Both scopes are children of `backgroundScope`'s job, so they end with the
 * test, but not in its context: work there is not waited for by `advanceUntilIdle`.
 */
internal fun TestScope.gapLab(mode: GapMode, failFast: Boolean = false): GapLab {
    val main = TestAppDispatchers(testScheduler).main
    return gapLab(GapSetup(mode, failFast), main)
}

/**
 * The same lab on an eager dispatcher: work runs at once when it is started from the test, as on the ViewModel's
 * scope (`Dispatchers.Main.immediate`), which the demo screen uses.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.eagerGapLab(mode: GapMode, failFast: Boolean = false): GapLab =
    gapLab(GapSetup(mode, failFast), UnconfinedTestDispatcher(testScheduler))

private fun TestScope.gapLab(setup: GapSetup, main: CoroutineDispatcher): GapLab {
    val end = backgroundScope.coroutineContext.job
    val io = TestAppDispatchers(testScheduler).io
    val applicationScope = ApplicationScope(CoroutineScope(SupervisorJob(end) + io)) {}
    return GapLab(setup, CoroutineScope(SupervisorJob(end) + main), applicationScope)
}
