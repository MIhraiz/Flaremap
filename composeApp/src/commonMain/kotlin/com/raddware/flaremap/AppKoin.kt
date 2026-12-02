package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.CommonModule
import com.raddware.flaremap.core.data.DataModule
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.logging.LoggingModule
import com.raddware.flaremap.feature.demo.impl.DemoModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.Koin
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.dsl.KoinAppDeclaration
import org.koin.mp.KoinPlatform
import org.koin.plugin.module.dsl.startKoin

/** This module's definitions, platform classes included: each platform source set adds its own. */
@Module
@ComponentScan
internal class AppModule {
    /**
     * The one application scope (ADR 0003 gap 4, ADR 0005): as long as the process, supervised, on the default
     * dispatcher (an assumption for the owner, PROC-01), so a write that must finish outlives the screen that asked for
     * it (MVI-11). A write that fails after its caller left is logged, never a crash (owner, 2026-12-02).
     */
    @Single
    fun applicationScope(dispatchers: AppDispatchers, logger: AppLogger): ApplicationScope =
        ApplicationScope(CoroutineScope(SupervisorJob() + dispatchers.default), lostWriteReporter(logger))
}

/** What the application scope logs; no user data (SEC-01). */
internal enum class ApplicationScopeEvent : LogEvent {
    /** A write failed after the screen that asked for it had left. */
    LostWriteFailure,
}

/**
 * Logs a write that failed after its caller left (ADR 0003, gap 4). The hook for the toast with Retry the owner asked
 * for, once the toast library lands.
 */
internal fun lostWriteReporter(logger: AppLogger): (Throwable) -> Unit = { failure ->
    logger.error(LogTag.Data, ApplicationScopeEvent.LostWriteFailure, failure)
}

/** Every module of the app, listed flat; a module left out fails the graph check (ADR 0005). */
@KoinApplication(
    modules = [AppModule::class, CommonModule::class, DataModule::class, LoggingModule::class, DemoModule::class],
)
internal class FlaremapKoinApplication

/**
 * Called once by each platform entry, which adds what only it has. The crash hook is installed straight after the
 * start, the earliest point at which the recorder exists; a crash while Koin starts is not recorded (ADR 0008).
 */
internal fun startAppKoin(platform: KoinAppDeclaration? = null) {
    startKoin<FlaremapKoinApplication>(platform)
    installCrashHook(KoinPlatform.getKoin())
}

/** Records every uncaught exception from now on, through [koin]'s `CrashRecorder` (ADR 0008). */
internal fun installCrashHook(koin: Koin) {
    koin.get<CrashHook>().install()
}
