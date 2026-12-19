package com.raddware.flaremap.architecturetests

private const val DATA_MAIN = "core/data/src/commonMain/kotlin/com/raddware/flaremap/core/data"
private const val DEMO_DETAIL_MAIN =
    "feature/demodetail/impl/src/commonMain/kotlin/com/raddware/flaremap/feature/demodetail/impl"

/** A file of a feature's `impl` `commonMain`, in its own package. */
private fun featureMain(feature: String, file: String): String =
    "feature/$feature/impl/src/commonMain/kotlin/com/raddware/flaremap/feature/$feature/impl/$file.kt"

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
    // Navigation 3 content keys are the library's `Any`; the back interception is keyed by them (ADR 0004, amendment
    // of 2026-12-14).
    Allowed(
        "core/designsystem/src/commonMain/kotlin/com/raddware/flaremap/core/designsystem/AppBackInterception.kt",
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
    Allowed("composeApp/src/jvmMain/kotlin/com/raddware/flaremap/DesktopShellShortcut.kt", adr = "0005"),
    Allowed("composeApp/src/jvmMain/kotlin/com/raddware/flaremap/DesktopWindowTitle.kt", adr = "0005"),
    Allowed("composeApp/src/androidMain/kotlin/com/raddware/flaremap/AndroidStart.kt", adr = "0005"),
    Allowed("composeApp/src/commonMain/kotlin/com/raddware/flaremap/App.kt", adr = "0005"),
    // The debug crash overlay, the root's part that reads the banner's Store (ADR 0010).
    Allowed("composeApp/src/commonDebugTools/kotlin/com/raddware/flaremap/CrashOverlay.kt", adr = "0005"),
    // Tests that start the application's graph.
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/AppKoinTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/AppTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/AppShellTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/AppStartupTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/UndoOfferOnPersonSwitchTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/DemoListSelectionTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/IllnessesListPaneTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/IllnessEditorFlowTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/PersonEditorNavigationTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/PersonEditorBackTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/PersonSwitcherAppTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/TodayAppTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/SettingsScreensTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonTest/kotlin/com/raddware/flaremap/LanguageSettingTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonDebugToolsTest/kotlin/com/raddware/flaremap/CrashFeedTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonDebugToolsTest/kotlin/com/raddware/flaremap/CrashBannerStoreTest.kt", adr = "0005"),
    Allowed("composeApp/src/commonDebugToolsTest/kotlin/com/raddware/flaremap/CrashOverlayBannerTest.kt", adr = "0005"),
    Allowed("composeApp/src/jvmTest/kotlin/com/raddware/flaremap/DesktopCrashOverlayTest.kt", adr = "0005"),
    Allowed("composeApp/src/jvmTest/kotlin/com/raddware/flaremap/DesktopWindowTitleTest.kt", adr = "0005"),
    Allowed("composeApp/src/jvmTest/kotlin/com/raddware/flaremap/DesktopBuildInfoTest.kt", adr = "0005"),
    Allowed("composeApp/src/jvmTest/kotlin/com/raddware/flaremap/DesktopAppTest.kt", adr = "0005"),
    Allowed("composeApp/src/jvmTest/kotlin/com/raddware/flaremap/DesktopShortcutsTest.kt", adr = "0005"),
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
        "$DEMO_DETAIL_MAIN/DemoDetailEntries.kt",
        adr = "0005",
    ),
    // The people feature's entry wrappers.
    Allowed(featureMain("people", "PeopleEntries"), adr = "0005"),
    // The Illnesses list's entry wrapper.
    Allowed(featureMain("illnesses", "IllnessesEntries"), adr = "0005"),
    // The settings feature's entry wrappers.
    Allowed(featureMain("settings", "SettingsEntries"), adr = "0005"),
    // Today's entry wrapper.
    Allowed(featureMain("today", "TodayEntries"), adr = "0005"),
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
        "$DEMO_DETAIL_MAIN/DemoDetailModule.kt",
        adr = "0005",
    ),
    Allowed(
        "$DEMO_DETAIL_MAIN/DemoDetailEntries.kt",
        adr = "0004",
    ),
    // The strings interfaces and their selectors, which `AppStrings` lists (ADR 0012, L10N-02).
    Allowed(
        "feature/demo/impl/src/commonMain/kotlin/com/raddware/flaremap/feature/demo/impl/DemoStrings.kt",
        adr = "0012",
    ),
    Allowed(
        "$DEMO_DETAIL_MAIN/DemoDetailStrings.kt",
        adr = "0012",
    ),
    Allowed(featureMain("people", "PeopleStrings"), adr = "0012"),
    // The P1 features' Koin modules and entry functions (P1 plan, K2).
    Allowed(featureMain("today", "TodayModule"), adr = "0005"),
    Allowed(featureMain("today", "TodayEntries"), adr = "0004"),
    Allowed(featureMain("people", "PeopleModule"), adr = "0005"),
    Allowed(featureMain("people", "PeopleEntries"), adr = "0004"),
    Allowed(featureMain("onboarding", "OnboardingModule"), adr = "0005"),
    Allowed(featureMain("onboarding", "OnboardingEntries"), adr = "0004"),
    Allowed(featureMain("illnesses", "IllnessesModule"), adr = "0005"),
    Allowed(featureMain("illnesses", "IllnessesEntries"), adr = "0004"),
    Allowed(featureMain("illnesses", "IllnessesStrings"), adr = "0012"),
    Allowed(featureMain("settings", "SettingsStrings"), adr = "0012"),
    Allowed(featureMain("today", "TodayStrings"), adr = "0012"),
    Allowed(featureMain("illnessdetail", "IllnessDetailModule"), adr = "0005"),
    Allowed(featureMain("illnessdetail", "IllnessDetailEntries"), adr = "0004"),
    Allowed(featureMain("checkin", "CheckInModule"), adr = "0005"),
    Allowed(featureMain("checkin", "CheckInEntries"), adr = "0004"),
    Allowed(featureMain("meals", "MealsModule"), adr = "0005"),
    Allowed(featureMain("meals", "MealsEntries"), adr = "0004"),
    Allowed(featureMain("sleep", "SleepModule"), adr = "0005"),
    Allowed(featureMain("sleep", "SleepEntries"), adr = "0004"),
    Allowed(featureMain("treatments", "TreatmentsModule"), adr = "0005"),
    Allowed(featureMain("treatments", "TreatmentsEntries"), adr = "0004"),
    Allowed(featureMain("flare", "FlareModule"), adr = "0005"),
    Allowed(featureMain("flare", "FlareEntries"), adr = "0004"),
    Allowed(featureMain("insights", "InsightsModule"), adr = "0005"),
    Allowed(featureMain("insights", "InsightsEntries"), adr = "0004"),
    Allowed(featureMain("reminders", "RemindersModule"), adr = "0005"),
    Allowed(featureMain("reminders", "RemindersEntries"), adr = "0004"),
    Allowed(featureMain("settings", "SettingsModule"), adr = "0005"),
    Allowed(featureMain("settings", "SettingsEntries"), adr = "0004"),
    Allowed(featureMain("lock", "LockModule"), adr = "0005"),
    Allowed(featureMain("lock", "LockEntries"), adr = "0004"),
)

/** DATA-04: files with an entity that belongs to no person. */
internal val ALLOWED_WITHOUT_PERSON = listOf(
    // The app-level setting table.
    Allowed("$DATA_MAIN/SettingEntity.kt", adr = "0006"),
    // The person table, the root that every person's rows point at (P1 plan, D1).
    Allowed("$DATA_MAIN/people/PersonEntity.kt", adr = "0006"),
    // The food tag list is one list shared by every person on the device (owner, 2026-12-09, Q10: "the accounts are
    // sharing the same device so there is nothing to hide here and this keeps everything simple").
    Allowed("$DATA_MAIN/meals/FoodTagEntity.kt", adr = "0006"),
)

/**
 * KT-08: the last-resort boundaries (owner, 2026-12-03, "Last-resort boundary"), each with the number of catch-alls it
 * holds. Each catches the specific types first, then logs or reports anything else and falls back safely; none crashes
 * the app or swallows a failure silently.
 */
internal val ALLOWED_CATCH_ALL = listOf(
    // The Store: the Processor's Flow `catch`, the `failureOutput` call and the Reducer call.
    AllowedCatchAll(
        "core/mvi/src/commonMain/kotlin/com/raddware/flaremap/core/mvi/Store.kt",
        adr = "0003",
        count = 3,
    ),
    // The debug crash feed's report building (owner, 2026-12-04): it drops the record and passes cancellation on.
    AllowedCatchAll(
        "composeApp/src/commonDebugTools/kotlin/com/raddware/flaremap/CrashFeed.kt",
        adr = "0010",
        count = 1,
    ),
    // The desktop's reduced-motion reads: `orNoPreference` and the file watch's `orUnwatched`.
    AllowedCatchAll(
        "composeApp/src/jvmMain/kotlin/com/raddware/flaremap/DesktopSystemReducedMotion.kt",
        adr = "0009",
        count = 2,
    ),
    // The Store test's handler, which collects what fail fast throws so that tests can assert on it.
    AllowedCatchAll(
        "core/mvi/src/commonTest/kotlin/com/raddware/flaremap/core/mvi/StoreTest.kt",
        adr = "0003",
        count = 1,
    ),
)

/** TEST-01: modules whose tests cannot be common. */
internal val ALLOWED_TEST_MODULES = listOf(
    Allowed(ARCHITECTURE_TESTS, adr = "0009"),
    // The pure logic of build tasks (owner, 2026-12-18).
    Allowed(BUILD_LOGIC, adr = "0013"),
)

internal val ALLOWED_FILES: List<Allowed> = ALLOWED_SUPPRESSIONS.map { it.file } + ALLOWED_ANY + ALLOWED_DISPATCHERS +
    ALLOWED_KOIN_LOOKUPS + ALLOWED_EXPECTS + ALLOWED_PUBLIC_IN_IMPL + ALLOWED_WITHOUT_PERSON +
    ALLOWED_CATCH_ALL.map { it.file }

internal operator fun List<Allowed>.contains(path: String): Boolean = any { it.path == path }
