package com.raddware.flaremap.architecturetests

import kotlin.test.Test

/** What finds, starts or hands out Koin: read from `koin-core` 4.2.2; the other Koin artifacts add theirs. */
private val LOOKUP_NAMES = listOf(
    "Koin",
    "KoinApplication",
    "Koin\\w*Component",
    "KoinPlatform\\w*",
    "KoinContext",
    "GlobalContext",
    "get",
    "getOrNull",
    "getAll",
    "startKoin\\w*",
    "koinApplication\\w*",
    "getKoin",
    "getKoinOrNull",
    "Scope",
    "getScopeOrNull",
    "getOrCreateScope",
    "createScope",
    "newScope",
    "new",
    "create",
    "inject",
    "injectOrNull",
    "koinInject",
    "koin\\w*ViewModel",
    "viewModel",
    "koinConfiguration\\w*",
    "KoinConfiguration",
    "KoinAppDeclaration",
    "withConfiguration\\w*",
    "(?:un)?loadKoinModules",
    "KoinExtension",
    "ExtensionManager",
    "\\w*Registry",
    "CoreResolver\\w*",
    "ResolutionContext",
    "ResolutionExtension",
)

/** The DSL that declares definitions by hand; `module` and `scope` are package names as well. */
private val DEFINITION_NAMES = listOf(
    "Module",
    "ModuleDeclaration",
    "ScopeDSL",
    "module\\b(?!\\s*\\.)",
    "scope\\b(?!\\s*\\.)",
    "lazyModule",
    "modules",
    "includes",
    "single",
    "factory",
    "scoped",
    "(?:single|factory|scoped)\\w*Of",
    "build(?:Single|Factory|Scoped)",
    "_?create\\w*Definition",
    "\\w+InstanceFactory",
    "Definition",
    "KoinDefinition",
    "BeanDefinition",
    "bind",
    "binds",
    "override",
    "onClose",
    "withOptions",
    "onOptions",
    "createdAtStart",
)

private val KOIN_NAMES = (LOOKUP_NAMES + DEFINITION_NAMES).joinToString("|")

/** A lookup or definition by name, or a star import that could bring one; the annotation packages hold no lookup. */
private val KOIN_LOOKUP = Regex(
    """\borg\.koin\.(?!(?:core|android)\.annotation\b)(?:\w+\.)*(?:(?:$KOIN_NAMES)\b|\*)""" +
        """|\bKoin(?:Scope)?Component\b""",
)

class DependencyInjectionRulesTest {
    @Test
    fun `DI-02 Koin lookups are in allowlisted files only`() {
        val files = Sources.files.filterNot { it.path in ALLOWED_KOIN_LOOKUPS }

        assertNone(matches(files.code(), KOIN_LOOKUP).map { "DI-02: $it" })
    }
}
