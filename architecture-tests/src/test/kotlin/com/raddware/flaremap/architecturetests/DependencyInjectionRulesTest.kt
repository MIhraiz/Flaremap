package com.raddware.flaremap.architecturetests

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * What finds, starts or hands out Koin, read from the 4.2.2 sources of `koin-core`, of `koin-compose-viewmodel`
 * with the `koin-compose` and `koin-core-viewmodel` it brings, and of `koin-android`.
 */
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
    "stopKoin",
    "koinApplication\\w*",
    "getKoin",
    "getKoinOrNull",
    "Scope",
    "getScopeOrNull",
    "getOrCreateScope",
    "create\\w*Scope",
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
    // koin-compose
    "KoinApplicationPreview",
    "KoinIsolatedContext",
    "KoinMultiplatformApplication",
    "KoinScope",
    "LocalKoin\\w*",
    "currentKoinScope",
    "rememberKoin\\w*",
    "UnknownKoinContext",
    "UnboundKoinScope",
    "Composition\\w*Loader",
    "ComposeContextWrapper",
    // koin-core-viewmodel and koin-compose-viewmodel
    "\\w*ViewModelFactory",
    "(?:lazy)?[rR]esolveViewModel",
    "getViewModelKey",
    "viewModelScope",
    "ViewModelScope\\w*",
    "ScopeViewModel",
    "defaultExtras",
    "toExtras",
    "emptyState",
    "SavedStateDefinition",
    "AndroidParametersHolder",
    // koin-android
    "android(?:Context|Application|Logger|FileProperties)",
    "AndroidLogger",
    "(?:setupKoin)?[fF]ragmentFactory",
    "KoinFragmentFactory",
    "KoinAndroidApplication",
    "AndroidScopeComponent",
    "(?:activity|activityRetained|fragment|service)Scope",
    "destroyServiceScope",
    "getKoinScope",
    "[sS]cope(?:Activity|Fragment|Service|HandlerViewModel)",
    "replace",
    "RetainedScopeActivity",
    "\\w*ScopeArchetype",
    "get(?:Activity)?ViewModel",
    "activityViewModel",
    "viewModelForClass",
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
    "(?:single|factory|scoped|viewModel|fragment)\\w*Of",
    "build(?:Single|Factory|Scoped|ViewModel)",
    "fragment",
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

/** A typealias of a `Store`, which Koin would key by the erased class and so confuse with every other Store (DI-03). */
private val STORE_ALIAS = Regex("""\btypealias\s+\w+\s*=\s*(?:[\w.]+\.)?Store\s*<""")

/** A Koin lookup of the shared Store interface or of `Store`, which every Store would answer to (DI-03). */
private val STORE_LOOKUP = Regex(
    """\b(?:get|getOrNull|getAll|inject|injectOrNull|koinInject|koinViewModel|viewModel|getViewModel)""" +
        """\s*<\s*(?:[\w.]+\.)?(?:StateStore|Store)\s*<""",
)

private val DEFINITION_ANNOTATIONS = listOf("Single", "Factory", "Scoped")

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

    @Test
    fun `DI-01 the test application lists the application's modules, then only the test directories`() {
        val application = modulesOf(Sources.text(APP_KOIN), "FlaremapKoinApplication")
        val test = modulesOf(Sources.text(TEST_APP_KOIN), "TestFlaremapKoinApplication")

        assertEquals(application + "TestDirectoriesModule", test, "DI-01: $TEST_APP_KOIN")
    }

    @Test
    fun `DI-03 no typealias of a Store`() {
        assertNone(matches(Sources.files.code(), STORE_ALIAS).map { "DI-03: $it" })
    }

    @Test
    fun `DI-03 a Koin definition function returns a type without type arguments`() {
        val violations = Sources.files.flatMap { file ->
            file.ko.functions(includeNested = true, includeLocal = false)
                .filter { function -> DEFINITION_ANNOTATIONS.any { file.isAnnotated(function, it) } }
                .filter { definition -> '<' in definition.returnType?.text.orEmpty() }
                .map { definition -> "${file.path}: ${definition.name}(): ${definition.returnType?.text}" }
        }

        assertNone(violations.map { "DI-03: $it" })
    }

    @Test
    fun `DI-03 a Koin definition function declares its return type`() {
        val violations = Sources.files.flatMap { file ->
            file.ko.functions(includeNested = true, includeLocal = false)
                .filter { definition -> DEFINITION_ANNOTATIONS.any { file.isAnnotated(definition, it) } }
                .filter { definition -> definition.returnType == null }
                .map { definition -> "${file.path}: ${definition.name}() has no declared return type" }
        }

        assertNone(violations.map { "DI-03: $it" })
    }

    @Test
    fun `DI-03 no Koin lookup of StateStore or Store, a Store is looked up by its own class`() {
        assertNone(matches(Sources.production.code(), STORE_LOOKUP).map { "DI-03: $it" })
    }

    /** The module class names in the `@KoinApplication` annotation directly before `class <name>`. */
    private fun modulesOf(text: String, name: String): List<String> {
        val annotation = Regex("""@KoinApplication\(\s*modules\s*=\s*\[([^\]]*)]\s*,?\s*\)\s*internal class $name\b""")
        val list = assertNotNull(annotation.find(text), "no @KoinApplication on $name").groupValues[1]
        val modules = Regex("""(\w+)::class""").findAll(list).map { it.groupValues[1] }.toList()
        assertTrue(modules.isNotEmpty(), "no modules on $name")
        return modules
    }
}

private const val APP_KOIN = "composeApp/src/commonMain/kotlin/com/raddware/flaremap/AppKoin.kt"
private const val TEST_APP_KOIN = "composeApp/src/commonTest/kotlin/com/raddware/flaremap/TestDirectories.kt"
