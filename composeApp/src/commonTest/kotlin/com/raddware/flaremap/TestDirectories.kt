package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.CommonModule
import com.raddware.flaremap.core.data.DataModule
import com.raddware.flaremap.core.logging.LoggingModule
import com.raddware.flaremap.feature.demo.impl.DemoModule
import com.raddware.flaremap.feature.demodetail.impl.DemoDetailModule
import org.koin.core.Koin
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.mp.KoinPlatform
import org.koin.plugin.module.dsl.startKoin
import kotlin.random.Random

/**
 * A new directory under the test's working directory (`build`), never created here, so a test can see whether
 * anything was written. Tests use it instead of the platform class, which points at the user's real app directory.
 */
internal class TestDirectories : AppDirectories {
    private val home = "build/app-test-${Random.nextLong().toULong()}"

    override val data: String = "$home/data"
    override val logs: String = "$home/logs"
}

/** A new [TestDirectories] for each started application. */
@Module
internal class TestDirectoriesModule {
    @Single
    fun directories(): AppDirectories = TestDirectories()
}

/**
 * The application's modules as [FlaremapKoinApplication] lists them (an architecture test keeps the two lists equal),
 * then [TestDirectoriesModule], loaded last, whose definition replaces the scanned platform `AppDirectories`.
 */
@KoinApplication(
    modules = [
        AppModule::class, CommonModule::class, DataModule::class, LoggingModule::class, DemoModule::class,
        DemoDetailModule::class, TestDirectoriesModule::class,
    ],
)
internal class TestFlaremapKoinApplication

/** Starts the application over test directories, as a platform entry starts the real one; stop it with `stopKoin`. */
internal fun startTestApp(): Koin {
    startKoin<TestFlaremapKoinApplication>()
    return KoinPlatform.getKoin()
}
