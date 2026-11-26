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
    }

    @Test
    fun theApplicationFindsTheDesktopClassByScanning() {
        val buildInfo = koinApplication<FlaremapKoinApplication>().koin.get<BuildInfo>()

        assertIs<DesktopBuildInfo>(buildInfo)
        assertEquals("Desktop", buildInfo.platform)
    }

    @Test
    fun withoutAPackageItIsADebugBuildWithNoVersion() {
        val buildInfo = DesktopBuildInfo()

        assertTrue(buildInfo.isDebug)
        assertEquals("", buildInfo.appVersion)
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
    }
}
