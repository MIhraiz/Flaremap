# 0006: Storage: Room 3 in `core:data`, settings, migration tests

- Status: Accepted for Room 3.0.3 (`androidx.room3`), KSP, `BundledSQLiteDriver`, `commonMain`, one
  `expect` constructor file with one suppression, migration tests in common code. Proposed for the
  module shape. Accepted by the owner on 2026-11-25: key-value storage in a Room table (plan, D1)
  and the test helper `expect` (plan, D5). Accepted by the owner on 2026-11-26: the builder `expect` (below,
  "Amended in C13").
- Date: 2026-11-25; amended 2026-11-26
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
- Builder: `setDriver(BundledSQLiteDriver())`, query context from `AppDispatchers.io`
  (`setQueryCoroutineContext`), file under `AppDirectories.data`. Created through the builder `expect` described under
  "Amended in C13". Running writes that must finish on a longer-lived scope is gap 4 (MVI-11,
  decided at the gate 2026-12-02); from C30 `RoomSettingsStore.put` runs on `core:common`'s `ApplicationScope`, so a
  setting written from a screen that leaves is still written.
- Schema export on, JSON committed under `core/data/schemas`, no destructive fallback (DATA-03).
  `checkRoomSchema` fails when the schema directory does not exist, the current version's JSON is missing or a
  database turns the export off.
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
  actuals for JVM and iOS. The Android actual would need a device and is not needed: common tests
  do not run as Android tests (ADR 0009, D12). Android is covered by running the same common code
  on the same bundled SQLite build.
- The proof at version 1 (C13) is "create version 1 from the exported schema and reopen it with its rows". That
  proves the harness, not a migration, and it does not validate: the helper validates only when it migrates.
  Opening the migrated file with the current database and validating it arrive with the first version bump and
  its first migration test. The JVM helper is a JUnit rule; C13 shows it works when created by hand from a common
  test, with the caller closing the connections.

## Amended in C13 (owner, 2026-11-26)

- Room 3.0.3 has no common builder: the common `Room` object declares only `MASTER_TABLE_NAME`, and
  `RoomDatabase.Builder` has no common constructor. Every platform declares `Room.databaseBuilder<T>(name, factory)`
  with the same signature, Android included without a `Context`. A common call to it passes every target
  compilation and fails only `compileCommonMainKotlinMetadata`, which is therefore a C13 gate.
- Decision (option A of three): a third `expect`, `internal expect fun appDatabaseBuilder(path: String):
  RoomDatabase.Builder<AppDatabase>` in `commonMain`, with one-line actuals in `androidMain`, `jvmMain` and `iosMain`
  calling that overload with an absolute path. It is on the KMP-02 allowlist. Rejected: a public `AppDatabase` built
  by platform classes in `:composeApp` (they cannot name the `internal` database, and it would expose the entities),
  and Koin-annotated platform classes in `core:data` (a KMP-02 exception as well, more code, and scanning outside
  `:composeApp` unproven).
- `RoomSettingsStore` turns `androidx.sqlite.SQLiteException`, the error type of the SQLite driver API that Room uses,
  into `AppError.Storage`; any other exception is a programming error and is not caught. Its constructor is restricted
  to the library group, so the failure test raises a genuine one through the bundled driver (invalid SQL on an
  in-memory connection) inside a fake DAO.
- `DataModule` (`@Module @ComponentScan`) provides the database and the DAO; `:composeApp` lists it from C15, when
  `AppDirectories` has its platform classes. A `core:data` test application stands in for them.

## Options rejected

- SQLDelight: decided against.
- Platform SQLite drivers: different SQLite versions per platform (DATA-01).
- A separate `core:database` module now: no second consumer of the raw database exists.
- Migration tests only in `jvmTest`: breaks "tests in common".

## Consequences

- The KMP-02 allowlist holds the constructor file, the builder file and the test helper; the KT-02 allowlist
  holds the constructor file's one suppression.
- Intel Macs cannot run the desktop app with the bundled driver.
- C13 proves the compilation: KSP runs with the Android multiplatform library plugin and for both iOS targets on
  a Windows host. Still unproven: Android's `Context`-free builder at run time, and how the iOS simulator test
  finds the schema directory (needs a Mac).

## Design check

- Patterns: Repository over DAOs; Adapter from entities to models at the module edge. Unit of Work
  is Room's transaction API, not wrapped. A generic repository base class was rejected.
- SOLID: interface segregation (features see small repository interfaces, never the database);
  dependency inversion through `AppDirectories` and `AppDispatchers`.
- Clean Architecture: entities do not leave `core:data`. Models are plain data classes in the same
  module; a separate domain module is not worth it until two data sources exist.
