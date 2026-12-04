package com.raddware.flaremap

import kotlin.test.Test
import kotlin.test.assertEquals

private const val FLAG = "flaremap.debugTools"

/** The build compiles the directory the flag names (ADR 0010, decision 3); the build tells this test the flag. */
class DebugToolsDirectoryTest {
    @Test
    fun theDirectoryTheFlagNamesIsCompiled() {
        val flag = System.getProperty(FLAG)

        assertEquals(flag?.toBooleanStrictOrNull(), DebugTools.IS_COMPILED_IN, "$FLAG is $flag")
    }
}
