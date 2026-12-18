package com.raddware.flaremap.architecturetests

import kotlin.test.Test
import kotlin.test.assertEquals

/** A rule means nothing if the scan looked in the wrong place. */
class ScanTest {
    @Test
    fun `every module of the settings file is scanned and nothing else is`() {
        val expected = Sources.modules.expectFound("modules") + BUILD_LOGIC

        assertEquals(expected.sorted(), Sources.files.map { it.module }.distinct().sorted())
    }

    @Test
    fun `known files of each kind are scanned`() {
        val known = setOf(
            "build-logic/build.gradle.kts",
            "composeApp/src/commonMain/kotlin/com/raddware/flaremap/App.kt",
            "composeApp/src/commonTest/kotlin/com/raddware/flaremap/AppTest.kt",
            "composeApp/src/iosMain/kotlin/com/raddware/flaremap/MainViewController.kt",
            "core/common/build.gradle.kts",
            "core/common/src/commonMain/kotlin/com/raddware/flaremap/core/common/Outcome.kt",
            "desktopApp/src/main/kotlin/com/raddware/flaremap/Main.kt",
            "settings.gradle.kts",
        )

        assertEquals(emptySet(), known - Sources.code.keys)
    }

    @Test
    fun `every allowlist entry exists and names its ADR`() {
        val missing = ALLOWED_FILES.filterNot { Sources.exists(it.path) } +
            ALLOWED_TEST_MODULES.filterNot { allowed -> Sources.files.any { it.module == allowed.path } }
        val unjustified = (ALLOWED_FILES + ALLOWED_TEST_MODULES).filterNot { Regex("""\d{4}""").matches(it.adr) }

        assertNone(missing.map { "${it.path} does not exist" } + unjustified.map { "${it.path} names no ADR" })
    }
}
