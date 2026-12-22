# 0006: Storage: Room 3 in `core:data`, settings, migration tests

- Status: Accepted for Room 3.0.3 (`androidx.room3`), KSP, `BundledSQLiteDriver`, `commonMain`, one
  `expect` constructor file with one suppression, migration tests in common code. Proposed for the
  module shape. Accepted by the owner on 2026-11-25: key-value storage in a Room table (plan, D1)
  and the test helper `expect` (plan, D5). Accepted by the owner on 2026-11-26: the builder `expect` (below,
  "Amended in C13").
- Date: 2026-11-25; amended 2026-11-26; amendment accepted by the owner 2026-12-14 (at most one "Me", `saveAsMe`; S633)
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

## Amendment, 2026-12-14: at most one "Me" and `saveAsMe` (design note; accepted)

- Status: Accepted by the owner, 2026-12-14 (S633), who also decided that saving a hidden person as "Me" is refused
  with its own message. It was written after the code: `PersonRepository.saveAsMe` and `PersonEditDao` were added
  with S611 and no design note (PROC-02, PROC-03). The rule itself is the owner's (S580, 2026-12-13), and so is the
  hidden constraint below (2026-12-14). Built with the person editor lane.
- Rules: DATA-02, DATA-03, ARCH-03, MVI-11, MOD-03, TEST-01.

Invariant: at most one row of `person` has the relation "Me". None is allowed (the "Me" person may be deleted or
changed to "Someone I care for").

Where it is kept: in `core:data`, not only in the editor, so no caller can break it.

- `create` and `update` never make a second "Me": with another person already "Me" they return `AppError.Invalid`
  and change nothing.
- `saveAsMe(personId or null, details)` is the one way to take "Me" over. It saves the person as "Me" whatever
  `details.relation` says, for an existing person or a new one, and moves any other "Me" to "Someone I care for".
  Errors are those of `create` and `update`: `Invalid` for a blank name, `NotFound` for an unknown id, `Storage`.
- Each of the three is one Room `@Transaction` in `PersonEditDao` (check, demotion, write), so two writes at the same
  time cannot leave two "Me" people, and a failure leaves the old "Me" as it was. They run on the application scope
  as every write does (MVI-11). `PersonEditDao` is a second DAO only because `PersonDao` was at detekt's function
  limit; both stay internal.
- No table, column or index changes, so no schema change (DATA-03).
- `FakePersonRepository` keeps the same rule, so feature tests cannot pass on a state the database refuses.

Why a separate function: taking "Me" from someone is a second, confirmed step in the editor (S610). With its own
function the plain save cannot demote anyone by accident, and the confirmed step is one call and one transaction.

"Me" is never hidden (owner, 2026-12-14): hiding is only for people the user cares for. This binds the hide feature
(SPEC I1), which is not built:

- `setHidden(personId, true)` for the "Me" person is refused with `AppError.Invalid` and changes nothing, checked in
  the same transaction as the write, in the DAO, as the one-"Me" rule is. The screen also does not offer it, but the
  data is the guard.
- Every write that makes a person "Me" must leave that person not hidden. Today `update`, `saveAsMe` and their DAO
  write do not touch `hidden`, so saving a hidden person as "Me" would break the rule. What that save does (unhide in
  the same transaction, or refuse) is the owner's to decide with the hide feature; it cannot happen before then,
  because nothing sets `hidden` yet.
- The person `saveAsMe` demotes becomes "Someone I care for" and so can be hidden afterwards; the demotion itself
  never hides anyone.
- It closes a gap of S611: there a hidden person could be "Me", and once the lock leaves hidden people out of what
  the editor sees, its question could not name them. With "Me" never hidden, the other "Me" is always one the editor
  can see.

Built: `setHidden` goes through `PersonEditDao.setHiddenChecked`, which reads the person's relation and writes in one
transaction, and returns `AppError.Invalid` for hiding "Me". `update` and `saveAsMe` of a hidden person as "Me" are
`Invalid` too, checked before anyone else is demoted, in the same transaction (`updateDetailsChecked`). The editor
tells the user to unhide them first (S633, S634). The fake follows both rules.

Tests the guard must have (repository and fake, common): hiding "Me" is `Invalid` and changes nothing; hiding someone
else works; hiding the person `saveAsMe` just demoted works; a hide and a `saveAsMe` of the same person at the same
time never leave a hidden "Me". Plants: the check removed; the check outside the transaction.

Options rejected: a unique partial index on the relation (Room has no annotation for it, so it would be raw SQL the
exported schema and `checkRoomSchema` do not see, and it could only fail a write, not demote); the check only in the
editor (any other caller, an import or a restore for one, could store two); a `takeMe` flag on the public `update`
and `create` (one forgotten default away from a silent demotion).

Design check:

- Patterns: Room's transaction as the unit of work, not wrapped, as this ADR already says; none added. A
  specification or validator object was rejected: two rules on one table do not earn one.
- SOLID: single responsibility, the invariant lives with the writes that can break it and nowhere else; interface
  segregation, the public interface gains one intent-named function and the flag stays internal.
- Clean Architecture: no domain type or use case. The rule is a storage invariant and the repository is the boundary
  every caller already crosses; a use case would be a second place to forget it.

## Amendment, 2026-12-19: the export format (design note; for the owner to review)

- Status: the owner decided one JSON file with everything and a CSV file per category (S875), in one ZIP (S898); the
  format below is the integrator's choice (S893 to S896, S940).
- Rules: ARCH-03, DATA-02, DATA-04 (named exception, S887), KT-08, L10N-06, TEST-01.

`DataInventory.export` returns one `ExportedFile`, `flaremap-YYYY-MM-DD.zip`, which writes itself in pieces when asked;
saving it is `core:platform`'s `FileExport`. Once asked, the export runs to its end on the `ApplicationScope`
(MVI-11).

- ZIP: written by one small common function (`writeZip`), because no platform API covers all three and no library was
  added: Android and the desktop have `java.util.zip`, iOS has no public API that writes a ZIP to a stream, so there
  would be two writers, and the one for iOS would need the files on disk first. Entries are stored, not compressed, with UTF-8 names and a CRC-32. The directory comes last, so a file cut off
  before its end does not open as a ZIP. Each entry's content is asked for when the writer reaches it and then let go,
  so photos join as one more entry each, whose content reads that photo's file. The JSON and CSV texts are still
  built in memory. There is no ZIP64: an entry that would pass 4 GiB is refused before it is written, with an
  `ExportTooLargeException` from `ExportedFile.writeTo`, the one failure that crosses the module as an exception,
  because the bytes are written long after `export` returned. `ExportWriter` in `:composeApp` maps it to `NotSaved` by
  type (ARCH-03). The photo work gives it a result and a message of its own and can check the size before the first byte,
  since a photo's size is known without reading it (S949).
- Test: `ZipReaderTest` is a JVM test and a named exception to TEST-01, because it reads the common writer's ZIP with
  Java's own readers, which no other target has; the bytes themselves are tested in common (`ZipArchiveTest`).

- JSON: `app`, `format` (1), `schema` (`PRAGMA user_version`), `exported` (UTC), and `tables`: each table by name with
  its rows, each row an object of its columns as SQLite stores them. `format` goes up when this layout changes;
  a changed table changes `schema` only, as a migration does. A restore reads the tables in the file's order, which puts
  a table after the ones it points at.
- The reader takes the rows by column name and stored type, not through the entities, so a new column is exported by
  itself. `ExportTable` lists the tables, and a test compares it with `sqlite_master`, so a new table fails the test
  until it is listed.
- Everything is read in one read transaction, so the files agree with each other.
- The CSV files in it are built from the same rows by pure code and are for reading, not for a restore.

Design check:

- Patterns: none added; one reader and pure functions over its rows, and the ZIP writer is one function over a list of
  entries that make their content when asked. An exporter class per category was rejected: six
  fixed sheets with one caller.
- SOLID: single responsibility, the reader knows SQLite, the sheets know the words, `csvText` knows CSV, `writeZip`
  knows ZIP and nothing of what is in it. The reader is an
  interface only so that a storage failure can be tested.
- Clean Architecture: the rows stay inside `core:data`; callers see names, types and bytes.

Options rejected: a copy of the database file (not readable by a person, and bound to SQLite); typed models per entity
(a column added to an entity and forgotten in the model would be lost without a failing test).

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
- ADR 0015 (proposed, 2026-12-22) puts a gate around the builder's driver and makes one explicit step the first
  to open the file, so a file that cannot be opened is named and never reaches a reader as an exception.

## Design check

- Patterns: Repository over DAOs; Adapter from entities to models at the module edge. Unit of Work
  is Room's transaction API, not wrapped. A generic repository base class was rejected.
- SOLID: interface segregation (features see small repository interfaces, never the database);
  dependency inversion through `AppDirectories` and `AppDispatchers`.
- Clean Architecture: entities do not leave `core:data`. Models are plain data classes in the same
  module; a separate domain module is not worth it until two data sources exist.
