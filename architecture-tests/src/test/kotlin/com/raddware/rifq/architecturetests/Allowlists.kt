package com.raddware.rifq.architecturetests

/**
 * What a rule lets through, and the ADR that justifies it. An entry is added in the commit that adds
 * the file: `ScanTest` fails on an entry without its file.
 */
internal class Allowed(val path: String, val adr: String)

/** KT-02. Room's database constructor file joins under ADR 0006. */
internal val ALLOWED_SUPPRESSIONS = emptyList<Allowed>()

/** KT-03. */
internal val ALLOWED_ANY = emptyList<Allowed>()

/** KT-05. The `core:common` DI file joins under ADR 0005. */
internal val ALLOWED_DISPATCHERS = emptyList<Allowed>()

/** DI-02. Composition roots and entry wrappers join under ADR 0005. */
internal val ALLOWED_KOIN_LOOKUPS = emptyList<Allowed>()

/** KMP-02. Room's database constructor and the migration test helper join under ADR 0006. */
internal val ALLOWED_EXPECTS = emptyList<Allowed>()

/** MOD-03: files of an `impl` module with public declarations. Entry functions join under ADR 0004. */
internal val ALLOWED_PUBLIC_IN_IMPL = emptyList<Allowed>()

/** DATA-04: files with an entity that belongs to no person. The setting table joins under ADR 0006. */
internal val ALLOWED_WITHOUT_PERSON = emptyList<Allowed>()

/** TEST-01: modules whose tests cannot be common. */
internal val ALLOWED_TEST_MODULES = listOf(Allowed(ARCHITECTURE_TESTS, adr = "0009"))

internal val ALLOWED_FILES: List<Allowed> = ALLOWED_SUPPRESSIONS + ALLOWED_ANY + ALLOWED_DISPATCHERS +
    ALLOWED_KOIN_LOOKUPS + ALLOWED_EXPECTS + ALLOWED_PUBLIC_IN_IMPL + ALLOWED_WITHOUT_PERSON

internal operator fun List<Allowed>.contains(path: String): Boolean = any { it.path == path }
