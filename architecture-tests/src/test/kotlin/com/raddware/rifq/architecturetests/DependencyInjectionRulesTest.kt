package com.raddware.rifq.architecturetests

import kotlin.test.Test

private val LOOKUP_NAMES = listOf(
    "Koin\\w*Component",
    "KoinPlatform\\w*",
    "KoinContext",
    "GlobalContext",
    "get",
    "getOrNull",
    "getAll",
    "getKoin",
    "inject",
    "injectOrNull",
    "koinInject",
    "koin\\w*ViewModel",
    "viewModel",
)

/** A lookup by name, or a star import that could bring one; the annotation packages hold no lookup. */
private val KOIN_LOOKUP = Regex(
    """\borg\.koin\.(?!(?:core|android)\.annotation\b)(?:\w+\.)*(?:(?:${LOOKUP_NAMES.joinToString("|")})\b|\*)""" +
        """|\bKoin(?:Scope)?Component\b""",
)

class DependencyInjectionRulesTest {
    @Test
    fun `DI-02 Koin lookups are in allowlisted files only`() {
        val files = Sources.files.filterNot { it.path in ALLOWED_KOIN_LOOKUPS }

        assertNone(matches(files.code(), KOIN_LOOKUP).map { "DI-02: $it" })
    }
}
