package com.raddware.flaremap

import com.raddware.flaremap.core.common.BuildInfo
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DesktopBuildInfoTest {
    @AfterTest
    fun clear() {
        System.clearProperty(VERSION_PROPERTY)
        System.clearProperty(DEBUG_PROPERTY)
    }

    @Test
    fun theApplicationFindsTheDesktopClassByScanning() {
        val buildInfo = koinApplication<FlaremapKoinApplication>().koin.get<BuildInfo>()

        assertIs<DesktopBuildInfo>(buildInfo)
        assertEquals("Desktop", buildInfo.platform)
    }

    /** The display size's Automatic reads the desktop by this text. */
    @Test
    fun itsPlatformTextIsTheOneTheDisplaySizeLooksFor() {
        assertEquals(DESKTOP_PLATFORM, DesktopBuildInfo().platform)
    }

    /** A report names the system by its name and version, and the desktop has no build number (ADR 0008). */
    @Test
    fun itNamesTheSystemAndHasNoBuildNumber() {
        val buildInfo = DesktopBuildInfo()

        assertEquals("${System.getProperty("os.name")} ${System.getProperty("os.version")}", buildInfo.systemVersion)
        assertEquals("", buildInfo.buildNumber)
    }

    @Test
    fun withoutTheRunPropertyItIsAReleaseBuildWithNoVersion() {
        val buildInfo = DesktopBuildInfo()

        assertFalse(buildInfo.isDebug)
        assertEquals("", buildInfo.appVersion)
    }

    @Test
    fun theRunPropertyMakesItADebugBuild() {
        System.setProperty(DEBUG_PROPERTY, "true")

        assertTrue(DesktopBuildInfo().isDebug)
    }

    @Test
    fun anyOtherValueOfTheRunPropertyIsAReleaseBuild() {
        System.setProperty(DEBUG_PROPERTY, "yes")

        assertFalse(DesktopBuildInfo().isDebug)
    }

    @Test
    fun aPackageGivesItsVersionAndIsNotADebugBuild() {
        System.setProperty(VERSION_PROPERTY, "1.0.0")

        val buildInfo = DesktopBuildInfo()

        assertFalse(buildInfo.isDebug)
        assertEquals("1.0.0", buildInfo.appVersion)
    }

    private companion object {
        const val VERSION_PROPERTY = "jpackage.app-version"
        const val DEBUG_PROPERTY = "flaremap.debug"
    }
}
