package com.raddware.flaremap.architecturetests

/**
 * What a rule lets through, and the ADR that justifies it. An entry is added in the commit that adds
 * the file: `ScanTest` fails on an entry without its file.
 */
internal class Allowed(val path: String, val adr: String)

/** KT-02. Room's database constructor file joins under ADR 0006. */
internal val ALLOWED_SUPPRESSIONS = emptyList<Allowed>()

/** KT-03. */
internal val ALLOWED_ANY = emptyList<Allowed>()

/** KT-05. */
internal val ALLOWED_DISPATCHERS = listOf(
    Allowed("core/common/src/commonMain/kotlin/com/raddware/flaremap/core/common/CommonModule.kt", adr = "0005"),
)

/** DI-02: composition roots (a test that starts Koin is one) and entry wrappers. */
internal val ALLOWED_KOIN_LOOKUPS = listOf(
    Allowed("core/common/src/commonTest/kotlin/com/raddware/flaremap/core/common/CommonModuleTest.kt", adr = "0005"),
    // The application and its start, once per platform entry, and the root that reads the navigator.
    Allowed("composeApp/src/commonMain/kotlin/com/raddware/flaremap/AppKoin.kt", adr = "0005"),
    Allowed("composeApp/src/androidMain/kotlin/com/raddware/flaremap/AndroidStart.kt", adr = "0005"),
    Allowed("composeApp/src/commonMain/kotlin/com/raddware/flaremap/App.kt", adr = "0005"),
    // Tests that start the application's graph.
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/AppKoinTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/AppTest.kt", adr = "0005"),
    Allowed("composeApp/src/jvmTest/kotlin/com/raddware/flaremap/DesktopBuildInfoTest.kt", adr = "0005"),
    Allowed("composeApp/src/jvmTest/kotlin/com/raddware/flaremap/DesktopAppTest.kt", adr = "0005"),
    Allowed("composeApp/src/iosTest/kotlin/com/raddware/flaremap/IosBuildInfoTest.kt", adr = "0005"),
    // The entry wrappers of the demo.
    Allowed(
        "feature/demo/impl/src/commonMain/kotlin/com/raddware/flaremap/feature/demo/impl/DemoEntries.kt",
        adr = "0005",
    ),
)

/** KMP-02. Room's database constructor and the migration test helper join under ADR 0006. */
internal val ALLOWED_EXPECTS = emptyList<Allowed>()

/** MOD-03: files of an `impl` module with public declarations. Entry functions are listed under ADR 0004. */
internal val ALLOWED_PUBLIC_IN_IMPL = listOf(
    // The Koin module class, which the `:composeApp` Koin application lists.
    Allowed(
        "feature/demo/impl/src/commonMain/kotlin/com/raddware/flaremap/feature/demo/impl/DemoModule.kt",
        adr = "0005",
    ),
    // The entry function, which the `:composeApp` host calls.
    Allowed(
        "feature/demo/impl/src/commonMain/kotlin/com/raddware/flaremap/feature/demo/impl/DemoEntries.kt",
        adr = "0004",
    ),
)

/** DATA-04: files with an entity that belongs to no person. The setting table joins under ADR 0006. */
internal val ALLOWED_WITHOUT_PERSON = emptyList<Allowed>()

/** TEST-01: modules whose tests cannot be common. */
internal val ALLOWED_TEST_MODULES = listOf(Allowed(ARCHITECTURE_TESTS, adr = "0009"))

internal val ALLOWED_FILES: List<Allowed> = ALLOWED_SUPPRESSIONS + ALLOWED_ANY + ALLOWED_DISPATCHERS +
    ALLOWED_KOIN_LOOKUPS + ALLOWED_EXPECTS + ALLOWED_PUBLIC_IN_IMPL + ALLOWED_WITHOUT_PERSON

internal operator fun List<Allowed>.contains(path: String): Boolean = any { it.path == path }
