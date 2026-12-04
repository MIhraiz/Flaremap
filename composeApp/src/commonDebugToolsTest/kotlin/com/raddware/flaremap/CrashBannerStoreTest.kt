package com.raddware.flaremap

import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.mvi.StoreFailure
import com.raddware.flaremap.core.testing.RecordingLogger
import org.koin.core.Koin
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame

/** The banner's Store at the window root (ADR 0010, decision 3): one for the process, which never feeds itself. */
class CrashBannerStoreTest {
    private val koin: Koin = koinApplication<TestFlaremapKoinApplication>().koin

    @AfterTest
    fun close() {
        koin.close()
    }

    @Test
    fun theBannersStoreIsOneSingle() {
        assertSame(koin.get<CrashBannerStore>(), koin.get<CrashBannerStore>())
    }

    /** Its failures are logged; the config is given no sink, so the banner cannot feed itself. */
    @Test
    fun aFailureOfTheBannersStoreIsLoggedAndNotFedBack() {
        val logger = RecordingLogger()
        val failure = IllegalStateException("reducer")

        val config = crashBannerConfig(logger)
        config.onFailure(StoreFailure.InReducer(failure))

        assertFalse(config.failFast)
        val logged =
            RecordingLogger.Entry(RecordingLogger.Level.Error, LogTag.Store, StoreFailureEvent.ReducerFailed, failure)
        assertEquals(listOf(logged), logger.entries)
    }
}
