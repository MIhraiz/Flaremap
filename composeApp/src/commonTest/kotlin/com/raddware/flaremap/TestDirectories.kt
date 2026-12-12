package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.CommonModule
import com.raddware.flaremap.core.data.DataModule
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.logging.LoggingModule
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
import org.koin.core.Koin
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.core.context.stopKoin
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

/**
 * A new [TestDirectories] for each started application, and an English device, so no test follows the language of
 * the machine it runs on (ADR 0012).
 */
@Module
internal class TestDirectoriesModule {
    @Single
    fun directories(): AppDirectories = TestDirectories()

    @Single
    fun deviceLanguage(): DeviceLanguage = FakeDeviceLanguage(AppLanguage.English.tag)
}

/**
 * The application's modules as [FlaremapKoinApplication] lists them (an architecture test keeps the two lists equal),
 * then [TestDirectoriesModule], loaded last, whose definitions replace the scanned platform `AppDirectories` and
 * `DeviceLanguage`.
 */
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
        TestDirectoriesModule::class,
    ],
)
internal class TestFlaremapKoinApplication

/**
 * Starts the application over test directories, as a platform entry starts the real one, with the start-up read of the
 * settings; stop it with [stopTestApp].
 */
internal fun startTestApp(): Koin {
    startKoin<TestFlaremapKoinApplication>()
    val koin = KoinPlatform.getKoin()
    startFollowingSettings(koin)
    return koin
}

/**
 * Stops what [startTestApp] started: the start-up read's scope first, so no follower of the settings outlives the test,
 * then Koin; nothing when no application was started. A definition's close callback exists only in Koin's DSL, which
 * the project does not use (DI-01).
 */
internal fun stopTestApp() {
    KoinPlatform.getKoinOrNull()?.get<StartupSettings>()?.stop()
    stopKoin()
}
