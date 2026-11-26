package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.CommonModule
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame

/** Stands in for the platform classes of `:composeApp`; the database is built but never opened here. */
@Module
internal class DataTestModule {
    @Single
    fun directories(): AppDirectories = object : AppDirectories {
        override val data: String = "build"
        override val logs: String = "build"
    }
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
