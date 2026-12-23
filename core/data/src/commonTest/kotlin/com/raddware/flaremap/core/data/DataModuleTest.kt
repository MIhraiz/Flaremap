package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.CommonModule
import com.raddware.flaremap.core.data.inventory.DataInventory
import com.raddware.flaremap.core.data.inventory.RoomDataInventory
import com.raddware.flaremap.core.data.onboarding.OnboardingIllnesses
import com.raddware.flaremap.core.data.onboarding.OnboardingProgress
import com.raddware.flaremap.core.data.onboarding.RoomOnboardingIllnesses
import com.raddware.flaremap.core.data.onboarding.RoomOnboardingProgress
import com.raddware.flaremap.core.data.opening.LoadedLibraries
import com.raddware.flaremap.core.data.opening.NativeLibraryLoad
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.RoomActivePerson
import com.raddware.flaremap.core.data.people.RoomPersonRepository
import com.raddware.flaremap.core.data.reminders.EveningTimeRepository
import com.raddware.flaremap.core.data.reminders.RoomEveningTimeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame

/**
 * Stands in for what `:composeApp` provides (its platform classes and the application scope); the database is built
 * but never opened here.
 */
@Module
internal class DataTestModule {
    @Single
    fun directories(): AppDirectories = object : AppDirectories {
        override val data: String = "build"
        override val logs: String = "build"
    }

    @Single
    fun libraries(): NativeLibraryLoad = LoadedLibraries

    @Single
    fun applicationScope(dispatchers: AppDispatchers): ApplicationScope =
        ApplicationScope(CoroutineScope(SupervisorJob() + dispatchers.io)) {}
}

@KoinApplication(modules = [DataModule::class, CommonModule::class, DataTestModule::class])
internal class DataTestApplication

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
