package com.raddware.flaremap.core.common

import org.koin.core.annotation.KoinApplication
import org.koin.core.context.stopKoin
import org.koin.plugin.module.dsl.startKoin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame

@KoinApplication(modules = [CommonModule::class])
internal class CommonTestApplication

class CommonModuleTest {
    @AfterTest
    fun stop() {
        stopKoin()
    }

    @Test
    fun startedKoinResolvesTheDispatchersAsOneInstance() {
        val koin = startKoin<CommonTestApplication>().koin

        val dispatchers = koin.get<AppDispatchers>()

        assertIs<DefaultAppDispatchers>(dispatchers)
        assertSame(dispatchers, koin.get<AppDispatchers>())
    }
}
