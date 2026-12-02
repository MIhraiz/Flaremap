package com.raddware.flaremap.feature.demo.impl

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.feature.demo.impl.candidate.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/** Listed by the `:composeApp` Koin application from C11 (ADR 0005). */
@Module
@ComponentScan
public class DemoModule {
    /**
     * The gap demo's longer-lived scope (gap 4), as long as the application: the demo's fake write finishes on it after
     * the screen's Store is cancelled. Inside the demo only until the gate (C30 adds the real one to `core:common`).
     */
    @Single
    internal fun applicationScope(dispatchers: AppDispatchers): ApplicationScope =
        ApplicationScope(CoroutineScope(SupervisorJob() + dispatchers.default))
}
