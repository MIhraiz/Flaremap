package com.raddware.flaremap

import com.raddware.flaremap.core.common.BuildInfo
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class IosBuildInfoTest {
    @Test
    fun theApplicationFindsTheIosClassByScanning() {
        val buildInfo = koinApplication<FlaremapKoinApplication>().koin.get<BuildInfo>()

        assertIs<IosBuildInfo>(buildInfo)
        assertEquals("iOS", buildInfo.platform)
    }

    @Test
    fun onlyYesIsADebugBuild() {
        assertTrue(isDebugBuild("YES"))
        assertFalse(isDebugBuild("NO"))
        assertFalse(isDebugBuild(null))
        assertFalse(isDebugBuild(""))
        assertFalse(isDebugBuild("yes"))
        assertFalse(isDebugBuild("$(FLAREMAP_DEBUG_BUILD)"))
    }
}
