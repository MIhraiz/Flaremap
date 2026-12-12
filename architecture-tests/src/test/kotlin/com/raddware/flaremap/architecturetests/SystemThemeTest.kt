package com.raddware.flaremap.architecturetests

import kotlin.test.Test
import kotlin.test.assertEquals

class SystemThemeTest {
    @Test
    fun `ADR 0007 the check finds calls, aliases, references and the system theme local`() {
        assertFound(
            "val dark = isSystemInDarkTheme()",
            "val dark = androidx.compose.foundation.isSystemInDarkTheme()",
            "import androidx.compose.foundation.isSystemInDarkTheme as systemDark\nval dark = systemDark()",
            "import androidx.compose.foundation.isSystemInDarkTheme as systemDark\nval read = ::systemDark",
            "val read = ::isSystemInDarkTheme",
            "val local = LocalSystemTheme.current",
            "fun f(darkTheme: Boolean = isSystemInDarkTheme()) {}",
        )
    }

    @Test
    fun `ADR 0007 the check passes code that does not read the system theme`() {
        assertNotFound(
            "import androidx.compose.foundation.isSystemInDarkTheme\nval x = 1",
            "val dark = AppTheme.isDarkTheme",
            "val name = \"isSystemInDarkTheme\"",
        )
    }

    @Test
    fun `ADR 0007 a read names the parameter it is the default of`() {
        val source = "fun f(darkTheme: Boolean = isSystemInDarkTheme(), x: Boolean = false) { isSystemInDarkTheme() }"
        val found = systemThemeReads(codeOf(source), setOf("isSystemInDarkTheme"))

        assertEquals(listOf("darkTheme", null), found.map { it.parameter })
    }

    private fun reads(source: String): List<SystemThemeRead> {
        val code = codeOf(source)
        return systemThemeReads(code, namesIn(code, "isSystemInDarkTheme"))
    }

    private fun assertFound(vararg sources: String) =
        assertNone(sources.filter { reads(it).size != 1 }.map { "not found once: $it" })

    private fun assertNotFound(vararg sources: String) =
        assertNone(sources.filter { reads(it).isNotEmpty() }.map { "found: $it" })
}
