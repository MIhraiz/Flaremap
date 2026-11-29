package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.logging.ThrowableFrames
import org.koin.plugin.module.dsl.koinApplication
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The desktop classes for the directories and the stack frames; nothing here reads or creates a directory. */
class DesktopPlatformValuesTest {
    @Test
    fun theApplicationFindsTheDesktopClassesByScanning() {
        val koin = koinApplication<FlaremapKoinApplication>().koin

        assertIs<DesktopAppDirectories>(koin.get<AppDirectories>())
        assertIs<DesktopThrowableFrames>(koin.get<ThrowableFrames>())
    }

    @Test
    fun windowsUsesTheLocalAppDataDirectory() {
        val home = desktopAppHome("Windows 11") { if (it == "LOCALAPPDATA") "C:/Users/u/AppData/Local" else null }

        assertEquals(File("C:/Users/u/AppData/Local", "Flaremap"), home)
    }

    @Test
    fun macOsUsesApplicationSupport() {
        val home = desktopAppHome("Mac OS X") { null }

        assertEquals(File(System.getProperty("user.home"), "Library/Application Support/Flaremap"), home)
    }

    @Test
    fun linuxUsesTheXdgDataHomeOrItsDefault() {
        val xdg = desktopAppHome("Linux") { if (it == "XDG_DATA_HOME") "/data" else null }

        assertEquals(File("/data", "flaremap"), xdg)
        assertEquals(
            File("${System.getProperty("user.home")}/.local/share", "flaremap"),
            desktopAppHome("Linux") { null },
        )
    }

    @Test
    fun framesAreTheJvmStackTraceWithLineNumbers() {
        val frames = DesktopThrowableFrames().of(IllegalStateException("not in the frames"))

        assertTrue(frames.first().startsWith("com.raddware.flaremap.DesktopPlatformValuesTest."), frames.first())
        assertTrue(frames.first().contains("DesktopPlatformValuesTest.kt:"), frames.first())
        assertTrue(frames.none { "not in the frames" in it })
    }
}
