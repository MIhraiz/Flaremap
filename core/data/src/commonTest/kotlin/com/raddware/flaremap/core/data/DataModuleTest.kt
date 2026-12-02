package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.CommonModule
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
}
