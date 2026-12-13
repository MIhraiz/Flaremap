package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.CommonModule
import com.raddware.flaremap.core.data.DataModule
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.logging.LoggingModule
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreFailure
import com.raddware.flaremap.core.toast.ToastModule
import com.raddware.flaremap.feature.checkin.impl.CheckInModule
import com.raddware.flaremap.feature.demo.impl.DemoModule
import com.raddware.flaremap.feature.demodetail.impl.DemoDetailModule
import com.raddware.flaremap.feature.flare.impl.FlareModule
import com.raddware.flaremap.feature.illnessdetail.impl.IllnessDetailModule
import com.raddware.flaremap.feature.illnesses.impl.IllnessesModule
import com.raddware.flaremap.feature.insights.impl.InsightsModule
import com.raddware.flaremap.feature.lock.impl.LockModule
import com.raddware.flaremap.feature.meals.impl.MealsModule
import com.raddware.flaremap.feature.onboarding.impl.OnboardingModule
import com.raddware.flaremap.feature.people.impl.PeopleModule
import com.raddware.flaremap.feature.reminders.impl.RemindersModule
import com.raddware.flaremap.feature.settings.impl.SettingsModule
import com.raddware.flaremap.feature.sleep.impl.SleepModule
import com.raddware.flaremap.feature.today.impl.TodayModule
import com.raddware.flaremap.feature.treatments.impl.TreatmentsModule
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

    /**
     * What the first frame waits for (owner, 2026-12-12), followed on its own supervised scope that lasts as long as
     * the process, on the default dispatcher. The store turns a storage error into a failed read; any other error is a
     * programming error and is not caught (KT-08), as when the root followed the settings.
     */
    @Single
    fun startupSettings(
        language: LanguageSetting,
        theme: ThemeSetting,
        motion: MotionSetting,
        displaySize: DisplaySizeSetting,
        dispatchers: AppDispatchers,
    ): StartupSettings = StartupSettings(
        language = language,
        theme = theme,
        motion = motion,
        displaySize = displaySize,
        scope = CoroutineScope(SupervisorJob() + dispatchers.default),
    )

    /**
     * How every Store handles failures (ADR 0003, MVI-08): never fail fast, debug builds included (owner, 2026-12-02:
     * "never to crash"); each failure is logged. Fail fast is for tests only (`StoreHarness`).
     */
    @Single
    fun storeConfig(logger: AppLogger, sink: CrashSink): StoreConfig =
        StoreConfig(failFast = false, onFailure = storeFailureReporter(logger, sink))
}

/** What a Store logs about a failure it caught; no user data (SEC-01). */
internal enum class StoreFailureEvent : LogEvent {
    /** A Processor threw; the Store went on. */
    ProcessorFailed,

    /** A Reducer threw; State is unchanged and the Store went on. */
    ReducerFailed,
}

/** Logs each failure a Store caught as an error with its cause, then tells [sink] (ADR 0010, decision 3). */
internal fun storeFailureReporter(logger: AppLogger, sink: CrashSink): (StoreFailure) -> Unit {
    val log = storeFailureLogger(logger)
    return { failure ->
        log(failure)
        sink.tell(failure.cause)
    }
}

/** Logs each failure a Store caught as an error with its cause; the debug crash banner's own Store uses this alone. */
internal fun storeFailureLogger(logger: AppLogger): (StoreFailure) -> Unit = { failure ->
    val event = when (failure) {
        is StoreFailure.InProcessor -> StoreFailureEvent.ProcessorFailed
        is StoreFailure.InReducer -> StoreFailureEvent.ReducerFailed
    }
    logger.error(LogTag.Store, event, failure.cause)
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
    modules = [
        AppModule::class,
        CommonModule::class,
        DataModule::class,
        LoggingModule::class,
        ToastModule::class,
        DemoModule::class,
        DemoDetailModule::class,
        TodayModule::class,
        PeopleModule::class,
        OnboardingModule::class,
        IllnessesModule::class,
        IllnessDetailModule::class,
        CheckInModule::class,
        MealsModule::class,
        SleepModule::class,
        TreatmentsModule::class,
        FlareModule::class,
        InsightsModule::class,
        RemindersModule::class,
        SettingsModule::class,
        LockModule::class,
    ],
)
internal class FlaremapKoinApplication

/**
 * Called once by each platform entry, which adds what only it has. The crash hook is installed straight after the
 * start, the earliest point at which the recorder exists; a crash while Koin starts is not recorded (ADR 0008).
 */
internal fun startAppKoin(platform: KoinAppDeclaration? = null) {
    startKoin<FlaremapKoinApplication>(platform)
    installCrashHook(KoinPlatform.getKoin())
    startFollowingSettings(KoinPlatform.getKoin())
}

/**
 * Starts reading the stored language, theme and motion at application start, before any window or activity, so the
 * first frame can wait for them and text outside composition follows the language (owner, 2026-12-12; S302).
 */
internal fun startFollowingSettings(koin: Koin) {
    koin.get<StartupSettings>().start()
}

/** Records every uncaught exception from now on, through [koin]'s `CrashRecorder` (ADR 0008). */
internal fun installCrashHook(koin: Koin) {
    koin.get<CrashHook>().install()
}
