# 0015: The start error: its causes, "Save a copy" and "Start fresh"

- Status: Proposed (2026-12-22), for the owner to accept. The screen, its wording and its buttons are the approved
  draft, `docs/designs/start-error-draft/` (owner, 2026-12-22; `REVIEW.md` holds every answer). This ADR decides how it
  is built. Five questions at the end are the owner's; the text says where an answer would change it. Nothing was built
  or run.
- Date: 2026-12-22
- Rules: PROC-01 to PROC-05, ARCH-01 to ARCH-03, MVI-04 to MVI-08, MVI-10 to MVI-14, DI-02, DI-03, KT-04, KT-05, KT-08,
  KMP-01, KMP-02, DATA-01, DATA-03, UI-10, UI-13, UI-16, TEST-01, TEST-02, SEC-01, SEC-02.
- Amends by a pointer: ADR 0006 (the builder's driver, and who opens the file first) and ADR 0014 (the start error's
  causes and actions; where the first start comes from). ADR 0008 is amended by the Logs lane, not here.
- Depends on work that is not on `main`: onboarding's stage 4 (`StartFollower`, `StartErrorScreen`, the `AppWindow`
  split; read on `lane/onboarding-app` at `c3f557b8`) and the Logs lane (the report builder and the email opening).

## Context

**What the code does** (stage 4 as read on `lane/onboarding-app`; the rest on `main` at `e21f3fba`):

- Koin holds one `AppDatabase` and every DAO for the life of the process (`core/data/.../DataModule.kt`). Its builder
  sets the bundled driver and no journal mode (`AppDatabaseBuilder.kt`).
- Every storage failure is one `AppError.Storage`, made from `SQLiteException` at 18 places; anything else is rethrown
  as a programming error (`storageFailures`, `RoomPersonRepository.kt`).
- `StartFollower` shows the start error when `OnboardingProgress.observeStart()` fails before a start is decided, and
  reads again after 5 seconds or on "Try again". It is not the first reader: `StartupSettings` reads four settings on
  the application scope at the app's start, and the root follows the logging and masking settings.
- `UnlockGate.ask` reads the App lock setting from the database and answers `null` when it cannot (`AppUnlockGate.kt`).
- `writeZip` takes each entry as one `ByteArray` and needs its CRC before its bytes (`ZipArchive.kt`). `ExportWriter`
  turns every `IOException` into `NotSaved`, whichever side failed (`ExportWriter.kt`).
- `core:data` has no file API: `kotlinx-io-core` is used by `:composeApp` and `core:logging` only.

**What the libraries do** (Room 3.0.3 and androidx.sqlite 2.7.1). The Gradle cache holds no sources jar for them, so the
sources jars of the same coordinates were fetched from Google's Maven repository and checked against the cached class
files; the JNI part is read from the natives inside the cached `sqlite-bundled-jvm` jar. Read, not run:

1. `SQLiteException` has a message and nothing else, and its constructor is restricted to the library group. On Android
   it is a typealias of `android.database.SQLException`. `androidx.sqlite.throwSQLiteException(errorCode, errorMsg)` is
   public and builds the same exception.
2. The message is `Error code: N`, followed by `, message: ...` only when SQLite gave one. A failed `open` has no
   message part. The Kotlin code (iOS) and the JNI code (Android, desktop) use the same format.
3. **Extended result codes are on** after a successful open, on every platform, so N can be an extended code (267,
   522, 1555). The primary code is `N and 0xFF`. The draft's section 3 says they are off; that is corrected here.
4. `BundledSQLiteDriver.open(fileName)` opens read-write and creates a missing file; `open(fileName, flags)` takes
   `SQLITE_OPEN_READONLY`. A file that is not a database fails at the first statement that reads it, not at `open`.
5. Room opens the file at the first use of a connection, not in `build()`. It then sets the busy timeout (3000 ms) and
   **the journal mode (WAL) before it reads `user_version`**, creates or migrates, and checks its identity hash. So a
   file from a newer app has already been touched when Room refuses it.
6. Room throws `IllegalStateException`, unwrapped, in three cases: no migration between the two versions, upwards or
   downwards ("A migration from X to Y was required but not found"); a changed schema under the same version ("Room
   cannot verify the data integrity"); and a lock file it cannot take ("Unable to open database '<file>'", which names
   the path). A SQLite failure stays a `SQLiteException`.
7. After a failed open the same `RoomDatabase` opens again at the next use: nothing stays configured and no connection
   stays in the pool.
8. `close()` is synchronous, does not wait for readers, and is final: a closed instance cannot be opened again.
9. Until it is configured, Room takes a file lock on `<database file>.lck` **before it asks the driver to open**
   (`RoomConnectionManager.openLocked`), lets it go when the attempt ends, and never deletes that file. With WAL it
   keeps up to four readers and one writer.
10. On the desktop a native library that does not load can arrive as an `IllegalStateException` ("Cannot find a
    suitable SQLite binary") at the first use of the driver.

**What follows from that.**

- The cause has to be read from the message of the exception that the open really threw. A later look at the file
  cannot repeat "no free space", which comes from a write.
- Today a file from a newer app, or a changed schema on a developer's device, ends the app: the `IllegalStateException`
  reaches whichever reader is first, and none of them catches it.
- A database that Koin has opened cannot be replaced: closing it is final and thirty repositories hold its DAOs. So the
  design must keep Koin's database from opening the file until the file is known to be good.

## Decision 1: one explicit open, and a gate on Koin's database

`core:data` gets a package `opening` with one public interface. Names are the implementer's to adjust.

```kotlin
public enum class StorageCause { Damaged, NewerVersion, NoSpace, InUse, NotKnown }

public sealed interface DataState {
    /** No attempt has ended yet. */
    public data object NotTried : DataState
    /** The data is open, and stays so for the process. [start] is the start read with it (ADR 0014). */
    public data class Opened(val start: StartPoint) : DataState
    /** [detail] is for the report only: the failure's type and raw message, never logged as they are. */
    public data class Refused(val cause: StorageCause, val detail: FailureDetail?) : DataState
}

public interface DataOpening {
    public val state: StateFlow<DataState>
    /** Tries to open the data, unless it is open. One attempt at a time; never throws. */
    public suspend fun open(): DataState
}
```

**An attempt**, under one lock (decision 6), in this order:

1. A pending reset is finished first (decision 4). If it cannot be, the answer is `Refused(NotKnown)`.
2. **The probe.** If the database file exists, it is opened read-only through the bundled driver and `PRAGMA
   user_version` is read, then the connection is closed. Only a version that was read and is above the app's refuses:
   `Refused(NewerVersion)`, and Room is not touched, so the file is not switched to WAL, migrated or created. A missing
   file is a first install and is not probed. **A probe that fails decides nothing**: its `SQLiteException` is dropped
   and the attempt goes on to step 3, whose exception is the one that is classified. An app that was ended leaves a
   `-wal` with no usable `-shm` at every start, and a read-only open may not manage that; healthy data must never be
   refused by the probe. The price: such a file from a newer app would reach Room and show as "not known".
3. **The opener's own database.** A second `AppDatabase` is built for this attempt with the plain bundled driver. One
   call forces Room's open (create, migrate, identity check) and reads the start with the same query
   `OnboardingProgress` uses. It is closed before the attempt ends, whatever happened.
4. On success the state becomes `Opened(start)`. It never changes again.

**The one place that catches.** Step 3 runs inside one `try` with two specific catches (KT-08):

- `SQLiteException`: the classifier names the cause from its message (decision 2).
- `IllegalStateException`: Room's three cases of context item 6. The cause is `NotKnown`. This catch surrounds only
  that call, so it cannot hide a programming error elsewhere.

Nothing else is caught. `CancellationException` passes. Before step 2 the opener uses the driver once on an in-memory
connection, outside that `try`, so a native library that does not load (context item 10; an Intel Mac, ADR 0006) is
never read as a storage failure with "Start fresh" beside it. It stays what it is today, the platform's own handling.

**The gate.** Koin's `AppDatabase` gets a driver that wraps the bundled one: `open` passes while the state is `Opened`
and otherwise throws through `throwSQLiteException` with a fixed message that holds no data. So:

- Every existing repository turns it into `AppError.Storage` with no change. Room's version and identity checks can
  run only inside the opener's `try`, because they come after the driver's `open`.
- While the start error is shown, Koin's database has never opened the file and holds no connection. "Save a copy" and
  "Start fresh" have nothing to close, and after "Start fresh" the same Koin instance opens the new file at its first
  use (context item 7). **No database is replaced and Koin's graph is not restarted.**
- The classifier never sees the gate's own exception: only the opener's exceptions are classified.

**The gate is the second guard, not the first.** Room takes its lock file before it reaches the gate (context item 9).
So a reader that uses Koin's database before the data is open creates and locks `.lck` for a moment, and where the lock
cannot be taken (a data folder that cannot be written) it receives Room's `IllegalStateException`, which no repository
catches. The first guard is therefore that nothing uses Koin's database before `Opened`.

**Who waits.** The first attempt is started at the app's start on the application scope, before the settings are read.
The readers that start with the app (`StartupSettings`, the language follower, the root's followers of the logging and
masking settings and of the undo offers) do not read until the state is `Opened`. For the first frame, `StartupSettings`
waits only until the state is no longer `NotTried`: after `Refused` it counts its four settings as read without reading
them, which leaves System, as decided for an unreadable setting. The wait is one function on `DataOpening`'s state, used
at those places; the building stage lists every reader that starts before the host. A test finds one that was
forgotten: the gate counts every call it gets before `Opened`, and both a healthy start and a start that stays refused
through several pauses, on the real graph, must count none.

**The follower** (amends ADR 0014's stage 4). `StartFollower` stays what it is. Its loop calls `open()` instead of
collecting `observeStart()` until a start is decided: `Refused` gives `Failed` with the cause, and the pause and "Try
again" are unchanged; `Opened(start)` is decided at once from that start. After that it follows `observeStart()` as
built. There is no moment in which the data is open and the start error is shown.

**Must opening be explicit?** Yes, for three reasons that each need it: a pending reset must be finished before any
open; the version must be read before Room touches the file; and Room's `IllegalStateException` must meet one catch
instead of the first reader.

Options rejected:

- **Catch where the start is read** (`observeStart`), with no explicit open. The settings readers reach Room first and
  are ended by the `IllegalStateException`; and Koin's database would hold connections on the start error.
- **Force the open on Koin's own database.** While the opener forces it, another reader can be the one that runs Room's
  check and receives its exception. The opener cannot be told apart from that reader inside a driver's blocking `open`.
- **Map `IllegalStateException` to `AppError.Storage` in every repository.** Eighteen catches of a type that also means
  a programming error.
- **A cause inside `AppError.Storage`.** Every repository would carry a cause that only one screen reads.
- **Ask the file again after a failed read** (a probe after the fact). It cannot reproduce a failed write, and it
  names the state a moment later, not the failure.
- **Block the gate's `open` until the first attempt ends.** It needs a blocking wait in common code on a database
  thread.
- **Restart Koin, or the process, after "Start fresh".** Every single, scope and platform hook would be built twice,
  and iOS cannot restart itself.

Cost: a healthy start opens the file twice, once by the opener and once by Koin's database. Unmeasured; expected to be
a few milliseconds, since the second open finds nothing to migrate.

## Decision 2: the classifier, and the test that pins it

A pure function in `core:data`: the message in, a `StorageCause` out.

| In the message | Cause |
|---|---|
| No `Error code: N` at its start | `NotKnown` |
| Primary code 11 (corrupt) or 26 (not a database) | `Damaged` |
| Primary code 13 (full) | `NoSpace` |
| Primary code 5 (busy), which comes after Room's 3-second wait | `InUse` |
| Anything else, 10 (I/O) and 14 (cannot open) included | `NotKnown` |

- The primary code is `N and 0xFF`, because N can be extended (context item 3).
- The number is read from the raw message before any masking; the masker turns it into `<number>` (ADR 0008). The
  report gets the cause as its own line.
- `NewerVersion` never comes from the classifier, only from the probe.

**The fallback** is `NotKnown` for everything the table does not name: the general message, with every action the
owner chose for it.

**The pin.** The classifier's tests do not use written-out messages. Each raises a real exception through the bundled
driver and asserts the cause: a file of random bytes (26); a real database with pages overwritten in its middle (11);
a database with `PRAGMA max_page_count` set low and then filled (13); a second connection holding `BEGIN EXCLUSIVE`
(5); a path whose folder does not exist (14, no message part). One more asserts the message of a failed statement
starts with `Error code: `. A library update that changes the text, or turns extended codes off or on, fails these
tests. They need real files: with question 5 answered (a) they are common tests and run on the JVM and on iOS; with (b)
the ones that write a file are JVM tests, a named exception to TEST-01. Android runs the same common code on the same
bundled SQLite and is not run (ADR 0006), which stays unverified.

Option rejected: a table of expected message strings. It would pass while the library changed under it.

## Decision 3: where the pieces live, and the screen's MVI

| Piece | Module | Why there |
|---|---|---|
| `DataOpening`, the gate, the probe, the classifier, the lock | `core:data`, `opening` | It owns the file, Room and the driver (ADR 0006) |
| The copy and the reset (decisions 4 and 5) | `core:data`, `opening` | They need the file's names and the same lock |
| The file calls they make | An internal interface, `DataFiles`, in `core:data` | So the order and a half-done delete are tested with a fake. Where its real implementation lives is question 5 |
| The streamed ZIP entry | `core:data`, `inventory` | `writeZip` is there |
| `askDevice` on `UnlockGate` | `core:platform`, implemented in `:composeApp` | Decision 7 |
| The screen, its Store, its strings | `:composeApp` | It stands outside the host and the shell, where `StartErrorScreen` already is |
| The report text and the email | The Logs lane's interfaces | Named by role: a builder that needs no database, and an opener with "not available" |

- `DataOpening`, the copy and the reset are Koin singles of `DataModule`, built without the database, so they work
  while it cannot be opened. They take `AppDirectories`, `AppDispatchers`, `ApplicationScope` and the clock.
- The DATA-01 review reads the builder: Koin's database uses the gate around `BundledSQLiteDriver`, the opener's uses
  it bare. Both are the same SQLite.
- `core:data`'s test application gets a gate that is already open, so the repository tests stay as they are.

**MVI.** ADR 0014's stage 4 rejected a Store for the follower, which has three values and one input. That stands: the
follower stays a plain class. The screen now has State of its own (a cause, a running action, a result, a dialog, a
sheet), so the screen gets a Store, as the shell has one:

- `StartErrorStore` is a Koin single bound to its own class (DI-03), built on `Store` with a pure Reducer, a Processor
  and a declared policy. It is a single, not an entry's ViewModel, because the screen is no entry of the host. It
  lives for the process, so a rotation or a resized window keeps the ticked box and a running action.
- **A named exception to MVI-01 and UI-06:** State has no `phase`, and the screen does not go through the shared
  screen-state composable. The screen is itself the app's error state: it has no loading, empty or content of its own
  (the draft's section 12), and the logo covers the wait. `ShellState` is built the same way. It holds the cause, the
  running action (retrying, saving, deleting), the confirmation
  dialog (ticked, its failure, whether a copy was saved), the report sheet, and one sealed `notice` for the status card
  (MVI-10): copy saved with its name, copy not written, data file not read, unlock not confirmed, update not built.
  No Effect: nothing here is safe to lose, and the screen has no toasts.
- The Processor calls `StartFollower.tryAgain()`, the copy, the reset, `UnlockGate.askDevice` and the report's
  interfaces. It never navigates: the move to onboarding is the follower's (decision 4). Copy and delete share one
  policy key, so only one of them runs.
- Work that must finish runs in `core:data` on the `ApplicationScope` (MVI-11), not in the Store's scope.
- The root tells the Store when the error is shown and left, as it tells the shell. On "left" the Reducer returns the
  first State, which closes every dialog; a result that arrives later reduces to nothing.
- The buttons for each cause are a pure function of the cause, with a table test (UI-10, UI-16; the table is the
  draft's section 3).

## Decision 4: "Start fresh"

```kotlin
public sealed interface ResetResult {
    public data object Done : ResetResult
    /** The marker could not be written, so no file was touched. */
    public data object NothingDeleted : ResetResult
    /** The marker is written and a file is still there. It is finished at the next attempt to open. */
    public data object Unfinished : ResetResult
    /** The data opened before the delete began. Nothing was deleted. */
    public data object DataOpened : ResetResult
}
```

**Deleted:** the database file, its `-wal`, `-shm` and `-journal` files, and Room's `.lck` file (best effort: it holds
no data, so one that stays never makes the delete unfinished); the iOS temporary
export folder, under the export's save lock, as the delete design says; photo files once they exist. Settings go with
the database. **Kept:** the logs and the crash record (owner, 2026-12-22), and every file the user saved or exported.

**The order**, on the `ApplicationScope` and under the lock:

1. If the state is `Opened`, answer `DataOpened` and stop.
2. Write the marker, an empty file `reset-pending` in the data directory. If that fails: `NothingDeleted`.
3. Delete `-wal`, `-shm`, `-journal` and `.lck`, then the database file, then the iOS folder. A file that is missing
   counts as deleted. If one stays: `Unfinished`, with the marker kept.
4. Remove the marker last. If only that fails, the answer is `Unfinished` too: the next attempt repeats steps 3 and 4,
   which find nothing left.

**Finishing later.** Every `open()` begins by looking for the marker and repeating steps 3 and 4, in this process and
at every later start. So the file is never opened while the marker exists: the remains of a half-done delete (a
database file without its `-wal`, which has lost commits) are never shown as the user's data, and a re-read cannot open
them. The same rule keeps a later start from deleting data that opened after a half-done delete.

**After `Done`** the Processor asks the follower to try again at once. The attempt creates the new file through the
opener's own database, reads "nobody", and answers `Opened` with onboarding at the name step; the follower puts the
navigator there with its existing "start over", which also drops a back stack that Android restored. Koin's database
opens the new file at its first use. No repository holds anything from the old file, because none ever read it.

**Windows.** This process holds no handle on the files: Koin's database never opened them, no reader touches it before
`Opened` (so `.lck` is not held either), and the opener's database is closed before the lock is released. A delete can
still be refused by another program (a backup tool, a virus scanner, a second
Flaremap); that is `Unfinished`. That `close()` has let go of the files when it returns is read from the source and is
proved by the JVM test of decision 9.

**A second window or process.** Android and iOS run one process; two windows share the Store, the lock and the
follower, so they show the same thing and one delete runs. The desktop has no guard against a second Flaremap process
today. On Windows its open files stop the delete (`Unfinished`). On macOS and Linux the delete succeeds under it and it
keeps writing to files that are gone. This ADR does not solve that: question 3.

**Language and theme** on the start error are System, since both are stored in the data that cannot be read (the
draft's section 10, approved).

Options rejected:

- **No marker.** A stop between two deletes leaves files that SQLite may open as an older state of the data.
- **Delete the main file first.** With the marker either order is safe; `-wal` first is the draft's order and never
  leaves a `-wal` beside a newer main file.
- **Empty the tables instead of deleting the file.** The damaged file is the one thing that cannot be written.
- **Close Koin's database and build another.** Context item 8: every DAO in the graph would point at a closed
  database.

## Decision 5: "Save a copy"

```kotlin
public sealed interface CopyResult<out T> {
    /** [answer] is what the caller's save returned. */
    public data class Asked<T>(val answer: T, val sourceFailed: Boolean) : CopyResult<T>
    /** The database file is missing, cannot be read, or is too large for the ZIP. No dialog opened. */
    public data object Unreadable : CopyResult<Nothing>
    /** The data opened before the copy began. Nothing was read. */
    public data object DataOpened : CopyResult<Nothing>
}

public interface DataFileCopy {
    public suspend fun <T> copy(save: suspend (ExportedFile) -> T): CopyResult<T>
}
```

- **One ZIP**, `flaremap-data-YYYY-MM-DD.zip`, with the database file and, when it exists and is not empty, its `-wal`
  file, under their own names. Stored, not compressed, by `writeZip`.
- **No connection is held**: Koin's database is behind the gate, the opener's is closed, and the lock keeps an attempt
  to open from running while the copy reads. SQLite's backup API and `VACUUM INTO` need a database that opens.
- **The export's route is reused as it is.** `:composeApp` passes a `save` that hands the `ExportedFile` to
  `FileExport.save`, so the dialogs, `ExportWriter`, the `.part` file and the iOS temporary copy are the export's.
- **A file too large for memory.** `ZipEntry` gains a streamed kind: its size and CRC-32 are measured in a first pass
  over the file, in pieces, and its bytes are written in a second pass. The in-memory kind stays for the export. The
  header and the directory stay as they are, so `ZipReaderTest`'s Java readers open the result. A data descriptor
  after the bytes was rejected: Java's stream reader refuses one on a stored entry.
- **Two passes, two messages.** The first pass runs before any dialog. A file that is missing, held or unreadable
  fails there: `Unreadable`, "Couldn't read the data file", and no dialog opens. The second pass runs inside the save;
  it compares the size and CRC with the first and fails the write if they differ or a read fails, and sets
  `sourceFailed`. So `NotSaved` with `sourceFailed` is the read message, and `NotSaved` without it is "Couldn't save
  the copy" with "Try again". `ExportWriter` does not change.
- **Larger than 4 GiB** is known from the first pass and answers `Unreadable` (S1073). There is no ZIP64.
- **While a reset is pending** the answer is `Unreadable`: what is left is not the data any more (S1076).
- The lock is held from the first pass to the end of the save, the dialog included (decision 6).

Options rejected: loading each file whole (a large database would not fit); a second ZIP writer; copying the two files
loose (the owner chose one ZIP); reading through a SQLite connection (it is what failed, and it would checkpoint).

## Decision 6: one lock for the re-read, the copy and the delete

One `Mutex` in `core:data` is held by an attempt to open, by the copy from its first read to the end of its save, and
by the reset. The state is written only while it is held.

- **No delete after an open.** The reset reads the state under the lock and deletes only when it is not `Opened`. The
  state becomes `Opened` only under the same lock. Koin's database can open the file only when the state is `Opened`.
  So a delete and an open connection cannot overlap, in either order, and nothing depends on timing.
- **A running copy or delete finishes first** (owner, answer 5): the 5-second re-read and "Try again" call `open()`,
  which waits for the lock. While the save dialog is open the app therefore does not open by itself (S1074).
- **A read that succeeds** changes the follower's state; the root shows the app and tells the Store, whose State
  returns to its first value, so every dialog and sheet closes (owner, answer 5).
- **The unlock prompt** is asked before the lock is taken. If the data opens while it shows, its answer is dropped: the
  action then answers `DataOpened` and nothing is copied or deleted (S1075).
- The lock is not re-entered: the Processor never calls the copy from inside the reset.

Option rejected: a flag in the Store that pauses the follower. The guarantee would sit in the UI layer, and a delete
that outlives its screen (MVI-11) would not be covered.

## Decision 7: the unlock

`UnlockGate` gains one member, beside the rule it already holds, so both rules for handing out or deleting data are in
one class:

```kotlin
/** For when the App lock setting cannot be read: asks whenever the device has a lock (owner, 2026-12-21). */
public suspend fun askDevice(reason: String): UnlockResult
```

- `DeviceLock.availability()` is `Available`: `unlock(reason)` is asked and its answer returned.
- It is `NoCredential` or `NotAvailable`: nothing is asked and the answer is `Unlocked` (S1079; the second half of
  question 1).
- The Processor: `Unlocked` goes on; `Cancelled` does nothing and shows nothing; anything else is the "Couldn't confirm
  it's you" notice, on the screen for the copy and inside the dialog for the delete, which keeps its ticked box.
- The reasons are two new strings. "Report a problem" never asks.

**A conflict the owner must settle (question 1).** The draft draws that card for "a failed or refused unlock". S783
(owner, 2026-12-18) made a failed unlock the same as a cancel on every platform, with four results and no `Failed`. As
built here the card shows only when the prompt answers `NoCredential` or `NotAvailable` after the device said it had a
lock, which is rare.

Option rejected: a start-error class of its own on `DeviceLock`, as `PrivacyUnlock` is. It works, but the second rule
would sit away from the first.

## Decision 8: never crash, specific catches, and what may be written down

- **Never crash** (owner; MVI-07, MVI-08). The opener never throws: every exception Room and the driver are known to
  throw at an open meets one of two catches. The copy and the reset answer with sealed results; their file calls catch
  `IOException` only. The gate's refusal is a `SQLiteException`, which every repository already handles. The Store's
  own last-resort catches are unchanged, and no entry is added to `ALLOWED_CATCH_ALL`.
- **What is not covered:** an `Error` (a native library that does not load, no memory). It is left to the platform as
  today.
- **A save that throws** something unexpected (a document provider) is handled as the export's Processor handles it.
- **KT-08.** The `IllegalStateException` catch is specific, surrounds two calls, and is the only one. It is named
  here so a reviewer does not read it as a catch-all.
- **SEC-01.** Logs get an event and the cause, both enums, and no exception: Room's "Unable to open database" names
  the file's path, and an `IOException` does too. The marker file is empty. The copy holds health data and goes only
  where the user puts it; the iOS temporary copy is removed by the export's own code and by "Start fresh".
- **The report** gets the failure's type and message from `Refused.detail`, through the masker. The owner accepted
  that a name can pass; the draft's proposal to mask paths as `<path>` was approved with it and belongs to the masker,
  so to the Logs lane. The report's "Message" line is not shipped before that pattern exists.
- **SEC-02.** Nothing is sent. "Update the app" opens nothing.

## Decision 9: tests

- **The classifier:** decision 2's real exceptions.
- **A really damaged file** (real files in a temporary directory, on the JVM; common or JVM-only as question 5 says):
  a database is created
  with rows through the real builder, closed, and damaged in three ways: random bytes over the whole file, pages
  overwritten in the middle, the file cut short. Each must give `Refused(Damaged)`, must leave the gate closed (a DAO
  call is `AppError.Storage`), must then let every file be deleted (on Windows this proves no handle is left), and
  after the reset the same Koin database must read "nobody". This is the proof of context items 7 and 8 and comes
  first in the build.
- **Newer version:** a file with `user_version` above the app's gives `NewerVersion`, and the file's bytes, journal
  mode and neighbours are unchanged afterwards. The file is left as an ended app leaves it, with a `-wal` that was not
  checkpointed and no `-shm`, not closed cleanly; the same state with the app's own version must open.
- **Room's `IllegalStateException`:** a file with the app's version and a changed table gives `NotKnown` and no throw.
- **The gate:** refused until `Opened`; a healthy start, and a start that stays refused through several pauses, each
  count no call at the gate before `Opened`. A data folder that cannot be written gives `NotKnown` and no throw.
- **The reset** (fake `DataFiles`): each delete failing in turn; the marker not writable; the marker left and
  finished by the next `open()`; `DataOpened` when the state is open; a file that is missing counts as deleted.
- **The copy:** the ZIP of a database with a `-wal` opens with Java's readers and holds both files byte for byte; a
  source that changes between the passes sets `sourceFailed`; a missing file is `Unreadable`; a file larger than a
  small test limit is refused; memory is not measured, the pieces are counted.
- **The lock:** an `open()` started during a copy or a reset ends after it; a reset started after `Opened` deletes
  nothing. With a test dispatcher (TEST-02).
- **The Store:** the Reducer table; the buttons per cause; the Processor with fakes for each result of the unlock, the
  copy and the reset; "left" closes everything; a late result changes nothing.
- **The root:** each cause shows its screen; a read that succeeds closes the dialog and shows the app; after "Start
  fresh" onboarding's first step shows.
- Plants, each reverted: the state check removed from the reset; the marker removed first; the `-wal` left out of the
  ZIP; the low byte not taken in the classifier; the gate opened before the attempt ends.

## Build stages

In `docs/plans/2026-12-05-p1-features.md`, under "Start error". In short: the classifier with the damaged-file proof,
and the streamed ZIP entry, can start now and run side by side; the opening, then the reset and the copy, follow in
`core:data` with one writer; the unlock member and the design-system parts run beside them; the follower, the Store
and the screen need onboarding's stage 4 on `main`; the report sheet needs the Logs lane. "Update the app" is a
placeholder with its own row.

## Not verified

- Everything in "What the libraries do" is read from sources and binaries, not run. The first build stage runs items
  4, 5, 7, 8 and 9.
- That a read-only open of a database in WAL mode, with a `-wal` beside it, reads `user_version` without changing or
  checkpointing anything, and what it does when the `-shm` is missing. A probe that fails decides nothing, so the
  risk is a wrong label for a newer file, not a refused healthy one.
- That the theme, motion and display size are read again when the data opens after the start error without "Start
  fresh" (a full disk freed, a program that let go). `StartupSettings` reads them once; whether the appearance
  follower picks them up was not traced. The language follower starts again with the root.
- That an Android device throws the same message text. Android's exception is the framework's class, built by the same
  JNI code; common tests do not run as Android tests.
- That a full disk gives code 13 at an open on each platform, and not an I/O error (10), which is `NotKnown`.
- The cost of opening the file twice at a healthy start.
- That kotlinx's stack-trace recovery, if it copies the exception, keeps its message (the classifier reads it).
- The Logs lane's interfaces: it has no commit yet, so they are named by role only.
- Onboarding's stage 4 is read on its branch and can change before it reaches `main`.
- Every platform's save dialog and unlock prompt from this screen, and everything on iOS (PROC-05).

## Questions for the owner

0. **A correction to the approved draft, to note.** The draft's section 3 and `REVIEW.md` say the error number is a
   primary result code because extended codes are off. The library turns them on (context item 3). The causes shown
   do not change; the classifier takes the low byte. The draft is not edited here.
1. **When does "Couldn't confirm it's you" show?** The draft says after a failed or refused unlock; S783 says a failed
   unlock is a cancel, which shows nothing. (a) Keep S783: the card shows only when the device has a lock and the
   prompt cannot be shown (recommended; nothing else changes). (b) Add a "failed" result to the device lock on all
   three platforms, so a failed try shows the card here; Settings would see it too. Also: when the platform has no lock
   the app can use (some Linux systems), the copy and the delete go on without asking (recommended), or are refused.
2. **"Cancel" after "Couldn't finish deleting".** (a) The delete is finished by itself at the next read, 5 seconds
   later at most, and at the next start, as the approved draft recommends (recommended; the dialog's "or cancel" then
   needs other words, since the data is not kept). (b) Cancel stops it for good: what is left is opened if it can be,
   which can be an older state of the data.
3. **A second Flaremap on the same computer.** (a) Leave it for now and record it (recommended for this build).
   (b) Let only one run: a second start brings the first to the front. It is a change of its own, in its own lane.
4. **iOS with no free space.** "Save a copy" is offered for that cause, but iOS writes the whole file into its
   temporary folder before its dialog opens, which needs the space that is missing. (a) Keep the button; it fails with
   "Couldn't save the copy" (recommended: freeing a little space makes it work). (b) Leave the button out on iOS for
   this cause.
5. **A library in one more module** (PROC-04). `org.jetbrains.kotlinx:kotlinx-io-core` 0.9.3, already approved and
   shipped in the app through `:composeApp` and `core:logging`, as an `implementation` dependency of `core:data`, to
   read and delete its own files. (a) Approve (recommended: the file code and its tests stay in common code and run on
   iOS too). (b) No: `DataFiles` becomes public and `:composeApp` implements it; the damaged-file test becomes a JVM
   test and a named exception to TEST-01.

## Integrator's choices

S1070 to S1079, in `docs/DECISIONS-TO-REVIEW.md`, each for the owner to review.

## Consequences

- No dependency is added by this ADR; question 5 proposes one use of an approved one.
- `core:data` gains one package and three public interfaces; `UnlockGate` gains one member; `ZipEntry` gains a kind.
- The app's start gains one step before the settings are read, and the file is opened twice.
- A file from a newer app, and a changed schema on a developer's device, no longer end the app.
- `OnboardingProgress.observeStart()` is unchanged; the follower takes its first start from `DataOpening`.

## Design check

- Patterns: Decorator for the gated driver, because Room offers no hook before its open; a sealed State and results in
  place of State classes. A Command object per action was rejected: three actions and one Processor. Kotlin's loan
  idiom (`copy { save }`) keeps the lock around the dialog.
- SOLID: single responsibility is under pressure in the opener (probe, open, classify, pending reset); the classifier
  and the file calls are separate pieces and the opener only orders them. Dependency inversion: `DataFiles` and the
  `save` function keep `core:data` free of the platform. Interface segregation: three small interfaces, not one.
- Clean Architecture: no domain type and no use case. The rule "never open what is being deleted" is a storage
  invariant and lives with the lock in `core:data`; the screen holds no part of it.
