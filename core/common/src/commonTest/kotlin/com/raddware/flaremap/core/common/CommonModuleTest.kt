package com.raddware.flaremap.core.common

import org.koin.core.annotation.KoinApplication
import org.koin.core.context.stopKoin
import org.koin.plugin.module.dsl.startKoin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.time.Clock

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

    @Test
    fun startedKoinResolvesTheClockToTheSystemClock() {
        val koin = startKoin<CommonTestApplication>().koin

        val clock = koin.get<Clock>()

        // Named as text: the architecture test allows the system clock's name in DI files only (KT-05).
        assertEquals("kotlin.time.Clock.System", clock::class.qualifiedName)
        assertSame(clock, koin.get<Clock>())
    }

    @Test
    fun startedKoinResolvesTheIdGeneratorAsOneUuidGenerator() {
        val koin = startKoin<CommonTestApplication>().koin

        val generator = koin.get<IdGenerator>()

        assertIs<UuidIdGenerator>(generator)
        assertSame(generator, koin.get<IdGenerator>())
    }

    @Test
    fun startedKoinResolvesTheTimeZoneSourceAsOneSystemSource() {
        val koin = startKoin<CommonTestApplication>().koin

        val source = koin.get<TimeZoneSource>()

        assertIs<SystemTimeZoneSource>(source)
        assertSame(source, koin.get<TimeZoneSource>())
    }
}
