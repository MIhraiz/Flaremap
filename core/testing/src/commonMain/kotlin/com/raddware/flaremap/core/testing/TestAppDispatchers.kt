package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler

/**
 * [AppDispatchers] for tests: main, default and io are separate test dispatchers that share the
 * given [scheduler] (pass `runTest`'s `testScheduler`), so a test controls virtual time and
 * ordering in one place (TEST-02).
 */
public class TestAppDispatchers(public val scheduler: TestCoroutineScheduler) : AppDispatchers {
    override val main: CoroutineDispatcher = StandardTestDispatcher(scheduler, name = "main")
    override val default: CoroutineDispatcher = StandardTestDispatcher(scheduler, name = "default")
    override val io: CoroutineDispatcher = StandardTestDispatcher(scheduler, name = "io")
}
