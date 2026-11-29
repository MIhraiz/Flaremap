package com.raddware.flaremap

import com.raddware.flaremap.core.common.CommonModule
import com.raddware.flaremap.core.data.DataModule
import com.raddware.flaremap.core.logging.LoggingModule
import com.raddware.flaremap.feature.demo.impl.DemoModule
import org.koin.core.Koin
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.mp.KoinPlatform
import org.koin.plugin.module.dsl.startKoin

/** This module's definitions, platform classes included: each platform source set adds its own. */
@Module
@ComponentScan
internal class AppModule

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
