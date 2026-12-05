package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.logging.ThrowableFrames
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The iOS classes for the directories, the stack frames and the crash hook; nothing here reads or creates a directory.
 */
class IosPlatformValuesTest {
    @Test
    fun theApplicationFindsTheIosClassesByScanning() {
        val koin = koinApplication<FlaremapKoinApplication>().koin

        assertIs<IosAppDirectories>(koin.get<AppDirectories>())
        assertIs<IosThrowableFrames>(koin.get<ThrowableFrames>())
        assertIs<IosCrashHook>(koin.get<CrashHook>())
    }

    @Test
    fun backNeverLeavesTheApp() {
        assertFalse(IosSystemBack().leavesAppAtRoot)
    }

    @Test
    fun framesAreGivenWithoutTheMessage() {
        val frames = IosThrowableFrames().of(IllegalStateException("not in the frames"))

        assertTrue(frames.isNotEmpty())
        assertTrue(frames.none { "not in the frames" in it })
    }
}
