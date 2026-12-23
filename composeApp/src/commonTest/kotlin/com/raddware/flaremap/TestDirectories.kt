package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.CommonModule
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.DataModule
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.logging.LoggingModule
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.toast.ToastModule
import com.raddware.flaremap.feature.checkin.impl.CheckInModule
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
import kotlinx.coroutines.runBlocking
import org.koin.core.Koin
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatform
import org.koin.plugin.module.dsl.startKoin
import kotlin.random.Random
import kotlin.test.assertIs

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
 * The application's graph over [directories], with nothing opened or read yet, as at the moment a platform entry has
 * started Koin; [startFollowingSettings] is what the entry does next. Stop it with [stopTestApp].
 */
internal fun startTestGraph(directories: AppDirectories = TestDirectories()): Koin {
    startKoin<TestFlaremapKoinApplication>()
    val koin = KoinPlatform.getKoin()
    koin.declare(directories)
    return koin
}

/**
 * Starts the application over [directories], as a platform entry starts the real one, with the start-up read of the
 * settings, and waits until the data is open, so a test can store what it needs; stop it with [stopTestApp].
 */
internal fun startTestApp(directories: AppDirectories = TestDirectories()): Koin {
    val koin = startTestGraph(directories)
    startFollowingSettings(koin)
    runBlocking { assertIs<DataState.Opened>(koin.get<DataOpening>().open()) }
    return koin
}

/**
 * Ends the started application and starts it again over the same directories. The app starts where the data says when
 * it opens (ADR 0015), so a test that stored a person starts the app again before it shows the root.
 */
internal fun restartTestApp(): Koin {
    val directories = KoinPlatform.getKoin().get<AppDirectories>()
    stopTestApp()
    return startTestApp(directories)
}

/**
 * Stores a person, as onboarding does, so the app starts on Today and not in onboarding (ADR 0014) after
 * [restartTestApp].
 */
internal suspend fun Koin.seedPerson(name: String = "Sam"): Person {
    val details = PersonDetails(name, Accent.Blue, IdentityShape.Square, Relation.CaredFor)
    return assertIs<Outcome.Success<Person>>(get<PersonRepository>().create(details)).value
}

/** Whether the root shows more than the logo: the app, or the start error. */
internal fun Koin.isAppShown(): Boolean = get<StartupSettings>().isContentComposed.value

/**
 * Stops what [startTestApp] started: the start-up read's scope first, so no follower of the settings outlives the test,
 * then Koin; nothing when no application was started. A definition's close callback exists only in Koin's DSL, which
 * the project does not use (DI-01).
 */
internal fun stopTestApp() {
    KoinPlatform.getKoinOrNull()?.get<StartupSettings>()?.stop()
    stopKoin()
}
