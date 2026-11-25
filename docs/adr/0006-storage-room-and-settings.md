# 0006: Storage: Room 3 in `core:data`, settings, migration tests

- Status: Accepted for Room 3.0.3 (`androidx.room3`), KSP, `BundledSQLiteDriver`, `commonMain`, one
  `expect` constructor file with one suppression, migration tests in common code. Proposed for the
  module shape. Accepted by the owner on 2026-11-25: key-value storage in a Room table (plan, D1)
  and the test helper `expect` (plan, D5).
- Date: 2026-11-25
- Rules: DATA-01 to DATA-04, KMP-02, KT-02, TEST-01, ARCH-03, MVI-11.

## Context

Checked on 2026-11-25 (Room 3 release notes, the multiplatform Room page, published sources and
module metadata):

- Plugin id `androidx.room3`, packages `androidx.room3.*`, extension `room3 { schemaDirectory(...) }`.
  The multiplatform page still shows the Room 2 block name; the release notes are followed.
- `room3-runtime` 3.0.3 depends on `androidx.sqlite` 2.7.1. `sqlite-bundled` 2.7.1 ships natives for
  Android, iOS, Linux, macOS arm64 and Windows x64. There is no Intel macOS native.
- The compiler is added per target (`kspAndroid`, `kspJvm`, `kspIosArm64`, `kspIosSimulatorArm64`).
- The constructor is `expect object ... : RoomDatabaseConstructor<T>` with
  `@Suppress("KotlinNoActualForExpect")`.
- `MigrationTestHelper` in `room3-testing` is itself an `expect class`. Its methods are common, its
  constructor differs per platform: JVM and iOS take a schema directory path; Android takes
  `Instrumentation`, so it needs a device.

## Decision

- `core:data` owns the database. `AppDatabase`, entities and DAOs are `internal` in `commonMain`;
  repositories and models are public and return `Outcome` or a `Flow` (ARCH-03, KT-06).
- Builder: `setDriver(BundledSQLiteDriver())`, query context from `AppDispatchers.io`, file under
  `AppDirectories.data`. Running writes that must finish on a longer-lived scope is gap 4 (MVI-11,
  provisional); it is added after the gate, not in the first version of this module.
- Schema export on, JSON committed under `core/data/schemas`, no destructive fallback (DATA-03).
  `checkRoomSchema` fails when the directory is not set or the current version's JSON is missing.
- Version 1 contains exactly one table (decision D1):
  - `setting(key TEXT PRIMARY KEY, value TEXT NOT NULL)` behind

    ```kotlin
    public interface SettingsStore {
        public fun observe(key: SettingKey): Flow<Outcome<String?>>
        public suspend fun put(key: SettingKey, value: String?): Outcome<Unit>
    }
    ```

    `SettingKey` is an enum with one entry per stored value (first: `LoggingEnabled` and
    `ThemeMode`); entries are added with the feature that needs them. Reads are asynchronous;
    ADR 0007 and ADR 0008 say how the two values needed at start are handled. The table is app-level, so it is on the DATA-04 allowlist.
- Migration tests: the test body is in `commonTest`. Construction needs one per-platform function,
  which is a second `expect` in test code. Allowed by the owner (D5):
  `expect fun migrationTestHelper(): MigrationTestHelper` in `core:data` test source sets only, with
  actuals for JVM and iOS. The Android actual would need a device; while `core:data` has no Android
  test source set, Android is covered by running the same common code on the same bundled SQLite
  build. If Android host tests are turned on project-wide (ADR 0009), this module needs an Android
  answer first and the question returns to the owner.
- The first proof at version 1 is "create from the exported schema, open with the current database,
  validate". That proves the harness, not a migration. The first real migration test arrives with
  the first version bump. The JVM helper is a JUnit rule; whether it works when created by hand
  from a common test is part of the proof.

## Options rejected

- SQLDelight: decided against.
- Platform SQLite drivers: different SQLite versions per platform (DATA-01).
- A separate `core:database` module now: no second consumer of the raw database exists.
- Migration tests only in `jvmTest`: breaks "tests in common".

## Consequences

- The KMP-02 allowlist holds the constructor file and the test helper; the KT-02 allowlist holds the
  constructor file's one suppression.
- Intel Macs cannot run the desktop app with the bundled driver.
- Unproven until the Room commit: KSP on the Android multiplatform library plugin and on iOS targets
  from a Windows host; the common no-`Context` builder on Android; how the iOS simulator test finds
  the schema directory (needs a Mac).

## Design check

- Patterns: Repository over DAOs; Adapter from entities to models at the module edge. Unit of Work
  is Room's transaction API, not wrapped. A generic repository base class was rejected.
- SOLID: interface segregation (features see small repository interfaces, never the database);
  dependency inversion through `AppDirectories` and `AppDispatchers`.
- Clean Architecture: entities do not leave `core:data`. Models are plain data classes in the same
  module; a separate domain module is not worth it until two data sources exist.
