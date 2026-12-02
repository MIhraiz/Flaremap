package com.raddware.flaremap.architecturetests

private const val DATA_MAIN = "core/data/src/commonMain/kotlin/com/raddware/flaremap/core/data"

/** KT-02: each file with the one diagnostic it may suppress. */
internal val ALLOWED_SUPPRESSIONS = listOf(
    // Room's database constructor: its actuals exist only in generated code.
    AllowedSuppression("$DATA_MAIN/AppDatabaseConstructor.kt", adr = "0006", id = "KotlinNoActualForExpect"),
)

/** KT-03. */
internal val ALLOWED_ANY = listOf(
    // Navigation 3 entry metadata is the library's `Map<String, Any>`.
    Allowed(
        "core/designsystem/src/commonMain/kotlin/com/raddware/flaremap/core/designsystem/AppPaneRole.kt",
        adr = "0004",
    ),
)

/** KT-05. */
internal val ALLOWED_DISPATCHERS = listOf(
    Allowed("core/common/src/commonMain/kotlin/com/raddware/flaremap/core/common/CommonModule.kt", adr = "0005"),
)

/** DI-02: composition roots (a test that starts Koin is one) and entry wrappers. */
internal val ALLOWED_KOIN_LOOKUPS = listOf(
    Allowed("core/common/src/commonTest/kotlin/com/raddware/flaremap/core/common/CommonModuleTest.kt", adr = "0005"),
    Allowed("core/data/src/commonTest/kotlin/com/raddware/flaremap/core/data/DataModuleTest.kt", adr = "0005"),
    Allowed(
        "core/logging/src/commonTest/kotlin/com/raddware/flaremap/core/logging/LoggingModuleTest.kt",
        adr = "0005",
    ),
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
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/LoggingSwitchTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/AppLoggingStartTest.kt", adr = "0005"),
    Allowed("composeApp/src/jvmTest/kotlin/com/raddware/flaremap/DesktopPlatformValuesTest.kt", adr = "0005"),
    Allowed("composeApp/src/jvmTest/kotlin/com/raddware/flaremap/DesktopCrashHookTest.kt", adr = "0005"),
    Allowed("composeApp/src/iosTest/kotlin/com/raddware/flaremap/IosPlatformValuesTest.kt", adr = "0005"),
    // The module that puts test directories in place of the platform class, for the tests above.
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/TestDirectories.kt", adr = "0005"),
    // The entry wrappers of the demo and of the proof slice's detail.
    Allowed(
        "feature/demo/impl/src/commonMain/kotlin/com/raddware/flaremap/feature/demo/impl/DemoEntries.kt",
        adr = "0005",
    ),
    Allowed(
        "feature/demodetail/impl/src/commonMain/kotlin/com/raddware/flaremap/feature/demodetail/impl/DemoDetailEntries.kt",
        adr = "0005",
    ),
)

/** KMP-02. */
internal val ALLOWED_EXPECTS = listOf(
    // Room's database constructor, whose actuals Room generates per target.
    Allowed("$DATA_MAIN/AppDatabaseConstructor.kt", adr = "0006"),
    // Room's builder, declared per platform with one signature but not in common code (owner, 2026-11-26).
    Allowed("$DATA_MAIN/AppDatabaseBuilder.kt", adr = "0006"),
    // The migration test helper, whose constructor differs per platform (decision D5).
    Allowed(
        "core/data/src/commonTest/kotlin/com/raddware/flaremap/core/data/MigrationTestHelper.kt",
        adr = "0006",
    ),
)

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
    Allowed(
        "feature/demodetail/impl/src/commonMain/kotlin/com/raddware/flaremap/feature/demodetail/impl/DemoDetailModule.kt",
        adr = "0005",
    ),
    Allowed(
        "feature/demodetail/impl/src/commonMain/kotlin/com/raddware/flaremap/feature/demodetail/impl/DemoDetailEntries.kt",
        adr = "0004",
    ),
)

/** DATA-04: files with an entity that belongs to no person. */
internal val ALLOWED_WITHOUT_PERSON = listOf(
    // The app-level setting table.
    Allowed("$DATA_MAIN/SettingEntity.kt", adr = "0006"),
)

/** TEST-01: modules whose tests cannot be common. */
internal val ALLOWED_TEST_MODULES = listOf(Allowed(ARCHITECTURE_TESTS, adr = "0009"))

internal val ALLOWED_FILES: List<Allowed> = ALLOWED_SUPPRESSIONS.map { it.file } + ALLOWED_ANY + ALLOWED_DISPATCHERS +
    ALLOWED_KOIN_LOOKUPS + ALLOWED_EXPECTS + ALLOWED_PUBLIC_IN_IMPL + ALLOWED_WITHOUT_PERSON

internal operator fun List<Allowed>.contains(path: String): Boolean = any { it.path == path }
