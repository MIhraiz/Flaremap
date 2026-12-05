package com.raddware.flaremap.core.platform

import kotlin.test.Test
import kotlin.test.assertEquals

/** The module is built and tested on every target before its first capability interface lands (P1 plan, lane P). */
class PlatformModuleTest {
    @Test
    fun theTestSourceSetRunsInThisPackage() {
        val packageName = PlatformModuleTest::class.qualifiedName?.substringBeforeLast('.')

        assertEquals("com.raddware.flaremap.core.platform", packageName)
    }
}
