package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.CommonModule
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.inventory.DataInventory
import com.raddware.flaremap.core.data.inventory.RoomDataInventory
import com.raddware.flaremap.core.data.onboarding.OnboardingIllnesses
import com.raddware.flaremap.core.data.onboarding.OnboardingProgress
import com.raddware.flaremap.core.data.onboarding.RoomOnboardingIllnesses
import com.raddware.flaremap.core.data.onboarding.RoomOnboardingProgress
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.opening.DataGate
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.LoadedLibraries
import com.raddware.flaremap.core.data.opening.NativeLibraryLoad
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.RoomActivePerson
import com.raddware.flaremap.core.data.people.RoomPersonRepository
import com.raddware.flaremap.core.data.reminders.EveningTimeRepository
import com.raddware.flaremap.core.data.reminders.RoomEveningTimeRepository
import com.raddware.flaremap.core.testing.FakeDataOpening
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

/**
 * Stands in for what `:composeApp` provides (its platform classes and the application scope), and for the opening of
 * the data, which is open from the start.
 */
@Module
internal class DataTestModule {
    @Single
    fun directories(): AppDirectories = object : AppDirectories {
        override val data: String = "build"
        override val logs: String = "build"
    }

    @Single
    fun opening(): DataOpening = FakeDataOpening()

    @Single
    fun libraries(): NativeLibraryLoad = LoadedLibraries

    @Single
    fun applicationScope(dispatchers: AppDispatchers): ApplicationScope =
        ApplicationScope(CoroutineScope(SupervisorJob() + dispatchers.io)) {}
}

@KoinApplication(modules = [DataModule::class, CommonModule::class, DataTestModule::class])
internal class DataTestApplication

/** The data that nobody has opened yet, in place of [DataTestModule]'s. */
@Module
internal class NotOpenedDataModule {
    @Single
    fun opening(): DataOpening = FakeDataOpening(DataState.NotTried)
}

@KoinApplication(
    modules = [DataModule::class, CommonModule::class, DataTestModule::class, NotOpenedDataModule::class],
)
internal class NotOpenedDataTestApplication

class DataModuleTest {
    @Test
    fun theSettingsStoreIsOneRoomSettingsStore() {
        val application = koinApplication<DataTestApplication>()
        try {
            val store = application.koin.get<SettingsStore>()

            assertIs<RoomSettingsStore>(store)
            assertSame(store, application.koin.get<SettingsStore>())
        } finally {
            application.koin.get<AppDatabase>().close()
            application.close()
        }
    }

    /** ADR 0015, decision 1: the app's own database has the gate around its driver, and the opening opens it. */
    @Test
    fun theDatabaseIsShutUntilTheDataIsOpen() = runTest {
        val application = koinApplication<NotOpenedDataTestApplication>()
        val koin = application.koin
        try {
            val store = koin.get<SettingsStore>()
            assertEquals(Outcome.Failure(AppError.Storage), store.observe(SettingKey.ThemeMode).first())
            assertEquals(1, koin.get<DataGate>().refusedOpens.value)

            assertIs<FakeDataOpening>(koin.get<DataOpening>()).arrive(DataState.Opened(StartPoint.App))

            assertIs<Outcome.Success<String?>>(store.observe(SettingKey.ThemeMode).first())
            assertEquals(1, koin.get<DataGate>().refusedOpens.value)
        } finally {
            koin.get<AppDatabase>().close()
            application.close()
        }
    }

    @Test
    fun theInventoryIsOneRoomInstance() {
        val application = koinApplication<DataTestApplication>()
        try {
            val inventory = application.koin.get<DataInventory>()

            assertIs<RoomDataInventory>(inventory)
            assertSame(inventory, application.koin.get<DataInventory>())
        } finally {
            application.koin.get<AppDatabase>().close()
            application.close()
        }
    }

    @Test
    fun theOnboardingContractsAreOneRoomInstanceEach() {
        val application = koinApplication<DataTestApplication>()
        try {
            val progress = application.koin.get<OnboardingProgress>()
            val illnesses = application.koin.get<OnboardingIllnesses>()

            assertIs<RoomOnboardingProgress>(progress)
            assertIs<RoomOnboardingIllnesses>(illnesses)
            assertSame(progress, application.koin.get<OnboardingProgress>())
            assertSame(illnesses, application.koin.get<OnboardingIllnesses>())
        } finally {
            application.koin.get<AppDatabase>().close()
            application.close()
        }
    }

    @Test
    fun theEveningTimeContractIsOneRoomInstance() {
        val application = koinApplication<DataTestApplication>()
        try {
            val evening = application.koin.get<EveningTimeRepository>()

            assertIs<RoomEveningTimeRepository>(evening)
            assertSame(evening, application.koin.get<EveningTimeRepository>())
        } finally {
            application.koin.get<AppDatabase>().close()
            application.close()
        }
    }

    @Test
    fun thePeopleContractsAreOneRoomInstanceEach() {
        val application = koinApplication<DataTestApplication>()
        try {
            val people = application.koin.get<PersonRepository>()
            val active = application.koin.get<ActivePerson>()

            assertIs<RoomPersonRepository>(people)
            assertIs<RoomActivePerson>(active)
            assertSame(people, application.koin.get<PersonRepository>())
            assertSame(active, application.koin.get<ActivePerson>())
        } finally {
            application.koin.get<AppDatabase>().close()
            application.close()
        }
    }
}
