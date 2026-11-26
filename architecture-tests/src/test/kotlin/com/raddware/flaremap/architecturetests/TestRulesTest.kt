package com.raddware.flaremap.architecturetests

import kotlin.test.Test

private val TEST_SOURCE_SET = Regex("""commonTest|androidHostTest|androidDeviceTest|jvmTest|ios\w*Test""")

class TestRulesTest {
    @Test
    fun `TEST-01 tests are in commonTest or a platform test source set`() {
        val tests = Sources.files.filter { it.isTest || hasTest(it) }.expectFound("test files")

        assertNone(
            tests
                .filterNot { it.module in ALLOWED_TEST_MODULES || TEST_SOURCE_SET.matches(it.sourceSet) }
                .map { "TEST-01: ${it.path}" },
        )
    }

    private fun hasTest(file: SourceFile): Boolean = file.namesOf("Test").any {
        Regex("""@(?:[\w.]+\.)?$it\b""").containsMatchIn(file.code)
    }
}
