# 0015: The start error: its causes, "Save a copy" and "Start fresh"

- Status: Accepted (owner, 2026-12-22). The screen, its wording and its buttons are the approved
  draft, `docs/designs/start-error-draft/` (owner, 2026-12-22; `REVIEW.md` holds every answer). This ADR decides how it
  is built. Its questions were answered on 2026-12-22 and the text follows the answers (section "Answers, 2026-12-22").
  All its stages were built on 2026-12-22 and 2026-12-23. Decisions 1 to 9 are the text as accepted, with dated notes
  where what was built differs; there the notes, the "Built" sections and the two amendments of 2026-12-23 hold. The
  amendments are the integrator's, for the owner to review. "What was built, in one place" is the short version, and
  what the owner still has to answer is one list in the plan, "Open questions about the start error".
- Date: 2026-12-22
- Rules: PROC-01 to PROC-05, ARCH-01 to ARCH-03, MVI-04 to MVI-08, MVI-10 to MVI-14, DI-02, DI-03, KT-04, KT-05, KT-08,
  KMP-01, KMP-02, DATA-01, DATA-03, UI-10, UI-13, UI-16, TEST-01, TEST-02, SEC-01, SEC-02.
- Amends by a pointer: ADR 0006 (the builder's driver, and who opens the file first) and ADR 0014 (the start error's
  causes and actions; where the first start comes from). ADR 0008 is amended by the Logs lane, not here.
- Depended on work that was not on `main` when it was written, and is now: onboarding's stage 4 (`StartFollower`,
  `StartErrorScreen`, the `AppWindow` split; read on `lane/onboarding-app` at `c3f557b8`) and the Logs lane (the report
  builder and the email opening).

## Context

**What the code did before this ADR** (stage 4 as read on `lane/onboarding-app`; the rest on `main` at `e21f3fba`):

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
- `core:data` had no file API. The owner approved `org.jetbrains.kotlinx:kotlinx-io-core` 0.9.3, already shipped
  through `:composeApp` and `core:logging`, as an `implementation` dependency of `core:data` (2026-12-22; PROC-04).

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
// LibraryNotLoaded and ResetPending were added on 2026-12-23 (S1111, S1193).
public enum class StorageCause { Damaged, NewerVersion, NoSpace, InUse, LibraryNotLoaded, ResetPending, NotKnown }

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

1. A pending reset is finished first (decision 4). If it cannot be, the answer is `Refused(ResetPending)`
   (amended on 2026-12-23, S1193; it was `NotKnown`).
2. **The probe.** If the database file exists, it is opened read-only through the bundled driver and `PRAGMA
   user_version` is read, then the connection is closed (since the amendment of 2026-12-23: after step 3). Only a
   version that was read and is above the app's refuses: `Refused(NewerVersion)`, and Room is not touched, so the file
   is not switched to WAL, migrated or created. A missing file is a first install and is not probed. **A probe that
   fails decides nothing**: its `SQLiteException` is dropped and the attempt goes on to step 3, whose exception is the
   one that is classified. An app that was ended leaves a `-wal` with no usable `-shm` at every start, and a read-only
   open may not manage that; healthy data must never be refused by the probe. The price: such a file from a newer app
   would reach Room and show as "not known".
3. **The opener's own database.** A second `AppDatabase` is built for this attempt with the plain bundled driver. One
   call forces Room's open (create, migrate, identity check) and reads the start with the same query
   `OnboardingProgress` uses. It is closed before the attempt ends, whatever happened.
4. On success the state becomes `Opened(start)`. It never changes again.

**The one place that catches.** Step 3 runs inside one `try` with two specific catches (KT-08):

- `SQLiteException`: the classifier names the cause from its message (decision 2).
- `IllegalStateException`: Room's three cases of context item 6. The cause is `NotKnown`. This catch surrounds only
  that call, so it cannot hide a programming error elsewhere.

*As built (2026-12-23):* a third `catch` only passes a cancellation on ("Built: SE1 to SE6"), and a native library that
does not load is a cause of its own, `LibraryNotLoaded`, in place of what the end of the next paragraph says ("Built:
SE8", S1111).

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

**Who waits.** The first attempt is started at the app's start on the application scope, before anything is read.
Every reader that starts before the host waits for `Opened` through one function on `DataOpening`'s state:

| Reader at the start | Reads | What shows until the data is open |
|---|---|---|
| `LanguageSetting`, followed from the app's start | `setting` | The device's language, English if the app does not have it |
| `ThemeSetting`, through `StartupSettings` and the theme's follower | `setting` | System |
| `MotionSetting`, the same way | `setting` | What the device says about reduced motion |
| `DisplaySizeSetting`, the same way | `setting` | Automatic |
| `LoggingSwitch` | `setting` | Lines wait in memory. After `Refused` the choice is "unknown", as after a failed read today: lines are dropped and a crash is still recorded |
| `MaskingSwitch` | `setting` | Nothing is applied, as before its first read today |
| `UndoOfferOnPersonSwitch` | the active person | Nothing: no offer can exist yet |
| `StartFollower` | the start | The logo; it gets its first start from `open()` itself |

- **A healthy start does not change.** The logo is held until the data is open, the four settings of `StartupSettings`
  are read and the start is decided, as today. The first frame is in the stored language and theme.
- **After `Refused`** the logo is released and the start error shows in the device's language and the System theme
  (S1072). *Replaced on 2026-12-23, see "Built: SE8", "What differs from decision 1":* `StartupSettings` was to count
  its four settings as read without reading them, and the theme's follower (`LocalAppProvider`) was to wait around the
  start error. As built, `isReady` stays false after `Refused`, and the start error has a root of its own
  (`StartErrorProvider`) with no setting's follower.
- **When the data opens later** (after "Try again", a re-read or "Start fresh"), the start error stays until the four
  settings have been read once, then the app shows. So the app's first frame is in the stored language and theme
  then too, and never changes them in view (S1084).
- The building stage lists the readers again from the code, since the table is read from `lane/onboarding-app`. A test
  finds one that was forgotten: the gate counts every call it gets before `Opened`, and both a healthy start and a
  start that stays refused through several pauses, on the real graph, must count none.

**The follower** (amends ADR 0014's stage 4). `StartFollower` stays what it is. Its loop calls `open()` instead of
collecting `observeStart()` until a start is decided: `Refused` gives `Failed` with the cause, and the pause and "Try
again" are unchanged; `Opened(start)` is decided at once from that start. After that it follows `observeStart()` as
built. The start error is shown while the data is open only as long as the four settings are read once (S1084).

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

**What two opens cost, and why they stay.** A healthy start now does three things where it did one:

- The probe: one read-only open through the driver and one statement that reads the file's first page. No Room.
- The opener's own database: Room's lock file, one connection, four settings statements, the version and the identity
  hash, the start query, and a close. When the last run was ended without closing, the close also wrote the `-wal`
  back into the main file. Since the amendment of 2026-12-23 it does not, and Koin's database does it later.
- Koin's database then opens as it does today, and finds nothing to create or migrate.

Each is a handful of local statements on a file the system has just read, behind the logo that already waits for five
reads; the estimate was a few milliseconds on a desktop and some tens at most on a phone. SE3 measured it on the JVM
("Built: SE1 to SE6"): 13 to 20 ms at a real start. SE8 measured it on the JVM again; on a phone it is still not
measured ("Not verified").

Could a healthy start open Koin's database directly, and take this path only after a failure? Looked at and rejected:

- **The start read can fail after a good open** (a damaged page in `person` or `setting`). Koin's database would then
  hold the file on the start error, and it can only be let go by closing it for good (context item 8). "Start fresh"
  would need a restart of the process, which is the thing this design avoids.
- **The gate would have to let everyone in while the opener forces the open.** A reader that was forgotten could then
  be the one that receives Room's exception. With an own database the gate stays shut until the file is known good,
  so the guarantee does not depend on every reader waiting.
- **A newer file would be touched by Room** before it is refused (context item 5).

**The probe could move behind a failure** (run it only when Room refuses, to tell "newer" from "not known"). That saves
the cheapest of the three steps and lets Room set its journal mode on a newer app's file. It is the fallback if the
measurement asks for one; it changes nothing else in this ADR.

## Decision 2: the classifier, and the test that pins it

A pure function in `core:data`: the message in, a `StorageCause` out.

| In the message | Cause |
|---|---|
| No `Error code: N` at its start | `NotKnown` |
| Primary code 11 (corrupt) or 26 (not a database) | `Damaged` |
| Primary code 13 (full) | `NoSpace` |
| Primary code 5 (busy), which comes after Room's 3-second wait, now twice (amendment) | `InUse` |
| Anything else, 10 (I/O) and 14 (cannot open) included | `NotKnown` |

- The primary code is `N and 0xFF`, because N can be extended (context item 3).
- The number is read from the raw message before any masking; the masker turns it into `<number>` (ADR 0008). The
  report gets the cause as its own line.
- Three causes never come from the classifier (the last two since 2026-12-23): `NewerVersion` comes only from the probe,
  `ResetPending` only from the marker of a delete that has not finished, `LibraryNotLoaded` only from the platform's own
  failure to load the library.

**The fallback** is `NotKnown` for everything the table does not name: the general message, with every action the
owner chose for it.

**The pin.** The classifier's tests do not use written-out messages. Each raises a real exception through the bundled
driver and asserts the cause: a file of random bytes (26); a real database with pages overwritten in its middle (11);
a database with `PRAGMA max_page_count` set low and then filled (13); a second connection holding `BEGIN EXCLUSIVE`
(5); a path whose folder does not exist (14, no message part). One more asserts the message of a failed statement
starts with `Error code: `. A library update that changes the text, or turns extended codes off or on, fails these
tests. They need real files and are common tests, written with `kotlinx-io-core`, so they run on the JVM and on iOS.
Android runs the same common code on the same
bundled SQLite and is not run (ADR 0006), which stays unverified.

Option rejected: a table of expected message strings. It would pass while the library changed under it.

## Decision 3: where the pieces live, and the screen's MVI

| Piece | Module | Why there |
|---|---|---|
| `DataOpening`, the gate, the probe, the classifier, the lock | `core:data`, `opening` | It owns the file, Room and the driver (ADR 0006) |
| The copy and the reset (decisions 4 and 5) | `core:data`, `opening` | They need the file's names and the same lock |
| The file calls they make | An internal interface, `DataFiles`, in `core:data`, implemented there on `kotlinx-io-core` | So the order and a half-done delete are tested with a fake |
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

*As built (2026-12-23),* where it differs from this list ("Built: SE9", "Built: SE10 and SE11"):

- The Processor calls `StartFollower.tryAgainNow()`, and `DataReset.startFresh` with the cause it may delete under.
- The Store follows `StartFollower` itself; the root tells it nothing.
- State also holds whether a file can be saved here. The notices are five for the screen (copy saved, copy not written,
  data file not read, unlock not confirmed, update not built) and three for the delete (nothing deleted, the delete
  broke, the delete has not finished).
- The table of buttons is in the plan, under "Start error". It has two causes the draft does not know:
  `LibraryNotLoaded` (S1113, a proposal) and `ResetPending` (S1193).

## Decision 4: "Start fresh"

What it needs and promises as built is in "What was built, in one place".

```kotlin
// NotOffered was added on 2026-12-23, with the function that startFresh asks (S1184, S1189).
public sealed interface ResetResult {
    public data object Done : ResetResult
    /** The marker could not be written, so no file was touched. */
    public data object NothingDeleted : ResetResult
    /** The marker is written and a file is still there. The app finishes it at the next attempt to open. */
    public data object Unfinished : ResetResult
    /** The data opened before the delete began. Nothing was deleted. */
    public data object DataOpened : ResetResult
    /** The data is refused for another cause than the delete was confirmed under. Nothing was deleted. */
    public data object NotOffered : ResetResult
}
```

**Deleted:** the database file, its `-wal`, `-shm` and `-journal` files, and Room's `.lck` file (best effort: it holds
no data, so one that stays never makes the delete unfinished); the iOS temporary
export folder, under the export's save lock, as the delete design says; photo files once they exist. Settings go with
the database. **Kept:** the logs and the crash record (owner, 2026-12-22), and every file the user saved or exported.
*As built:* the iOS export folder is not touched by the delete (S1197; open question 17 in the plan).

**The order**, on the `ApplicationScope` and under the lock:

1. If the state is `Opened`, answer `DataOpened` and stop. If it is refused for a cause the delete was not confirmed
   under, answer `NotOffered` and stop (since 2026-12-23).
2. Write the marker, an empty file `reset-pending` in the data directory. If that fails: `NothingDeleted`. If it is
   there all the same and cannot be removed, the delete goes on (S1088).
3. Delete `-wal`, `-shm`, `-journal` and `.lck`, then the database file, then the iOS folder. A file that is missing
   counts as deleted. If one stays: `Unfinished`, with the marker kept.
4. Remove the marker last. If only that fails, the answer is `Unfinished` too: the next attempt repeats steps 3 and 4,
   which find nothing left.

**Finishing later.** Every `open()` begins by looking for the marker and repeating steps 3 and 4, in this process and
at every later start. So the file is never opened while the marker exists: the remains of a half-done delete (a
database file without its `-wal`, which has lost commits) are never shown as the user's data, and a re-read cannot open
them. The same rule keeps a later start from deleting data that opened after a half-done delete.

**A delete that did not finish** (integrator's choice on the coordinator's answer, 2026-12-22; S1081). The app finishes
it by itself at the next read, 5 seconds later at most, or at the next start. (As built the first of these reads comes
at once, and then one every 5 seconds.) The dialog says so and offers no "Cancel", because the data is not kept; it
stays so while the delete is tried again, and whatever that attempt says, until the question closes (S1190), and one
that opens while the delete is still pending is the same (S1193). This replaces the draft's wording for `Unfinished`;
`NothingDeleted` keeps the draft's "Nothing was deleted" with "Try again" and "Cancel". Draft words (UI-14; the Arabic
is a draft, as the page's):

| | English | Arabic |
|---|---|---|
| Title | Couldn't finish deleting | تعذّر إكمال الحذف |
| Text | Flaremap will finish deleting by itself, now or the next time it opens. | سيُكمل Flaremap الحذف تلقائيًا، الآن أو عند فتحه في المرة القادمة. |
| Filled button | Try again | حاول مجددًا |
| Second button | Close | إغلاق |

**After `Done`** the Processor asks the follower to try again at once (as built after `Unfinished` too). The attempt
creates the new file through the opener's own database, reads "nobody", and answers `Opened` with onboarding at the name
step; the follower puts the navigator there with its existing "start over", which also drops a back stack that Android
restored. Koin's database opens the new file at its first use. No repository holds anything from the old file, because
none ever read it.

**Windows.** This process holds no handle on the files: Koin's database never opened them, no reader touches it before
`Opened` (so `.lck` is not held either), and the opener's database is closed before the lock is released. A delete can
still be refused by another program (a backup tool, a virus scanner, a second
Flaremap); that is `Unfinished`. That `close()` has let go of the files when it returns is read from the source and is
proved by the JVM test of decision 9.

**A second window or process.** Android and iOS run one process; two windows share the Store, the lock and the
follower, so they show the same thing and one delete runs. The desktop has no guard against a second Flaremap process
today. On Windows its open files stop the delete (`Unfinished`). On macOS and Linux the delete succeeds under it and it
keeps writing to files that are gone. This ADR does not solve that. It is recorded as a plan item (S1082).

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
- **While a reset is pending** the answer is `Unreadable`: what is left is not the data any more (S1076). As built the
  screen does not offer the copy then (S1193).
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
  returns to its first value, so every dialog and sheet closes (owner, answer 5). As built the Store sees it by itself.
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
- It is `NoCredential` or `NotAvailable`: nothing is asked and the answer is `Unlocked`. The owner's rule is "whenever
  the device has a screen lock", and a device with no lock the app can use has none to ask (S1079).
- The Processor: `Unlocked` goes on; `Cancelled` does nothing and shows nothing; anything else is the "Couldn't confirm
  it's you" notice, on the screen for the copy and inside the dialog for the delete, which keeps its ticked box.
- The reasons are two new strings. "Report a problem" never asks.

**The failure card** (integrator's choice on the coordinator's answer, 2026-12-22; S1080). The draft draws "Couldn't
confirm it's you" for "a failed or refused unlock". S783 (owner, 2026-12-18) made a failed unlock the same as a cancel
on every platform, and that stands: a failed try shows nothing. The card shows only when the device said it had a lock
and the prompt then could not be shown (`NoCredential` or `NotAvailable` from `unlock`), which is rare.

Option rejected: a start-error class of its own on `DeviceLock`, as `PrivacyUnlock` is. It works, but the second rule
would sit away from the first.

## Decision 8: never crash, specific catches, and what may be written down

- **Never crash** (owner; MVI-07, MVI-08). The opener never throws: every exception Room and the driver are known to
  throw at an open meets one of two catches. The copy and the reset answer with sealed results; their file calls catch
  `IOException` only. The gate's refusal is a `SQLiteException`, which every repository already handles. The Store's
  own last-resort catches are unchanged, and no entry is added to `ALLOWED_CATCH_ALL`.
- **What is not covered:** an `Error` such as no memory. It is left to the platform as today. A native library that does
  not load is a cause since SE8 (S1111).
- **A save that throws** something unexpected (a document provider) is handled as the export's Processor handles it.
- **KT-08.** The `IllegalStateException` catch is specific, surrounds two calls, and is the only one. It is named
  here so a reviewer does not read it as a catch-all.
- **SEC-01.** Logs get an event and the cause, both enums, and no exception: Room's "Unable to open database" names
  the file's path, and an `IOException` does too. The marker file is empty. The copy holds health data and goes only
  where the user puts it; the iOS temporary copy is removed by the export's own code and by "Start fresh" (as built
  only by the export's own code, S1197).
- **The report** gets the failure's type and message from `Refused.detail`, through the masker. The owner accepted
  that a name can pass; the draft's proposal to mask paths as `<path>` was approved with it and belongs to the masker,
  so to the Logs lane, which builds it. The report's "Message" line is not shipped before that pattern exists. (Both
  are on `main` since 2026-12-23.)
- **SEC-02.** Nothing is sent. "Update the app" opens nothing.

## Decision 9: tests

- **The classifier:** decision 2's real exceptions.
- **A really damaged file** (a common test on real files in a temporary directory; the JVM run is the proof on Windows):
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

In `docs/plans/2026-12-05-p1-features.md`, under "Start error"; all of them are built. The order was, in short: the
classifier with the damaged-file proof, and the streamed ZIP entry, first and side by side; the opening,
then the reset and the copy, follow in `core:data` with one writer; the unlock member and the design-system parts
beside them; the follower, the Store and the screen after onboarding's stage 4; the report sheet after the Logs lane. "Update the app" is a placeholder with its own row.

## Built: SE1 to SE6, 2026-12-22

Run on the JVM on Windows, on real files. At this stage nothing called the opening, the reset or the copy, and Koin's
database had no gate; SE8 put `GatedDriver` around the driver in `DataModule.database`.

**What the libraries do, now run.** Items 1 to 4, 6 and 7 hold: the number is always at the start of the message (a
failed `open` is `Error code: 14` and nothing else), and extended codes are on (1555 was raised). After an open that
was refused every file could be deleted at once and the same `RoomDatabase` opened a new one; after a read that failed
the files could be deleted once the database was closed. Of item 9, Room makes the `.lck` file and leaves it.
The coroutines library copies an exception on its way to the caller and keeps its message, so the classifier can read it.

**What differs from the text above:**

- **The probe can leave files.** The database and its `-wal` keep every byte, but a read-only open of a file in WAL mode
  makes an empty `-wal` where there is none and a `-shm`, and leaves them. Both are harmless: SQLite makes them itself
  at the next open, and the copy leaves an empty `-wal` out. So a newer file's neighbours do change (decision 9).
- **Damage is seen where the start reads.** Pages overwritten elsewhere open as healthy data, and the screen that reads
  them shows its own storage error (S1085). Finding them at the start would mean reading the whole file.
- **Damage that the `-wal` covers is not seen:** SQLite takes a page from there first, so a database whose first page was
  overwritten opened with its data, because its `-wal` held that page.
- **A file cut to nothing is a new database** to SQLite, so it opens with nobody, and SQLite deletes a `-wal` beside it,
  with the writes in it. Open question for the owner (S1086).
- **Room compares a hash, not the tables:** a column added by hand passes. A changed `@Entity` changes the hash and is
  refused, which is the case that matters.
- **Room makes the data folder** when it is missing. Only a folder that cannot be made or used is refused.
- **A cancelled attempt** is an `IllegalStateException` too, so the opener has a third `catch` that passes it on.
  No test needs it: without it, the dispatcher change around the attempt still reports the cancellation.
- **"Start fresh" does not touch the iOS temporary export folder** (decision 4). It belongs to `:composeApp`, which
  empties it at every start and after every save; the delete flow's lane gives it a function to call. This differs from
  the accepted text (S1197).

**The cost of two opens.** Time in ms from the first call to the start and four settings read, median (highest), today
and with `open()` first. "Real start": ten new processes each, the libraries' loading included, the JVM's own not.
"Again": twenty in one warm process.

| Data left by the last run | Real start: today | with `open()` | Again: today | with `open()` |
|---|---|---|---|---|
| Nothing, 0.4 MB | 232 (248) | 252 (274) | 5.4 (6.5) | 7.2 (8.4) |
| 20,000 rows, 12 MB | 235 (248) | 248 (265) | 4.9 (5.7) | 6.8 (10.9) |
| 200,000 rows, 116 MB | 237 (243) | 250 (270) | 4.1 (5.5) | 5.9 (8.7) |
| Nothing, the app was ended, all in a 0.4 MB `-wal` | 236 (254) | 252 (263) | 3.5 (4.0) | 7.9 (8.4) |
| The app was ended with 12 MB in the `-wal` | 244 (259) | 297 (355) | 9.6 (10.6) | 39.5 (52.9) |
| The app was ended with 116 MB in the `-wal` | 300 (308) | 756 (782) | 65 (76) | 514 (566) |

So it adds 13 to 20 ms at a real start when the `-wal` is small, whatever the size of the data; the probe is under 1
ms of it. That is more than the few milliseconds estimated for a desktop. With 12 MB in the `-wal` it adds 53 ms, with
116 MB 456 ms.

The time beyond that is mostly the opener's close, which writes the `-wal` back into the database: without that, 12 MB
cost what a small `-wal` does (the amendment of 2026-12-23). Not measured, only concluded: that the app does
not leave a `-wal` that large. SQLite's default is to write it back once it passes about 4 MB, so it would take one
single write of that size, and none is known in the app. The fallback of decision 1, the probe only after a failure,
would save under 1 ms of a normal start (some 60 to 70 ms with 116 MB in the `-wal`); most of the cost is the second
open, which only a different design avoids.

## What a refusal does to the files, 2026-12-23

Run on the JVM on Windows, with real files as an ended app leaves them: older data in the database, the last writes only
in the `-wal`. This is what an attempt did before the amendment below.

| What was refused | The database | The `-wal` | Lost before the copy reads |
|---|---|---|---|
| Header or a page the start reads damaged, or other tables, with a whole `-wal` | The `-wal`'s pages are written into it | Deleted | Nothing |
| The same, with a damaged entry in the `-wal` | The entries before the damage are written into it | Deleted | The damaged entry and every whole one after it. With a damaged `-wal` header, all of it |
| Database cut short | Unchanged | Unchanged | Nothing |
| A newer version, refused by the probe | Unchanged | Unchanged | Nothing |

SQLite does this when the last connection to a file closes, and the opener's own database was the last one. It takes
damage in both files, or a damaged `-wal` and changed tables, for something to be lost.

## Amendment of 2026-12-23: the probe's connection stays open

An integrator's choice, not the owner's decision; for the owner to review (S1110). It replaces "then the connection is
closed" in step 2 of decision 1.

- **The probe's read-only connection stays open until Room's attempt has ended.** Room's connection is then never the
  last one, and the read-only one writes nothing back when it closes. So the copy finds both files as they were: in 18
  combinations of damage to the database, to the `-wal` and to the tables every byte is the same after the attempt,
  refused or not (`RefusedFilesTest`).
- **It is closed before `open()` returns**, inside the same lock, also when the attempt is cancelled or throws. The
  tests delete the files after each of these, which Windows refuses while anything holds them, so "Start fresh" still
  works.
- **An attempt that ends in `InUse` is tried once more without that connection.** Room asks for the journal mode
  TRUNCATE on an Android phone that calls itself low on memory, and SQLite leaves WAL only for a sole connection. A
  database moved there from another phone would otherwise be refused at every start. **This second try runs
  unprotected:** if Room refuses the data in it, the `-wal` is treated as in the table above.
- **What it costs when another program really holds the file:** Room waits about 3 s for it in each try, so the start
  error shows after 7.5 s and not after 3.7 s (measured on the JVM). The logo stays that much longer, and so does "Try
  again".
- **After an ended app the opener no longer writes the `-wal` back.** Koin's database does it when it closes or when
  the `-wal` has grown, as before this ADR.

**The cost of a start**, measured again on the JVM, median in ms. "Without" is a start with no `open()`, "before" the
opener as SE3 built it and "now" with this amendment. The three took turns in random order, 15 new processes each for a
real start and 30 times in one warm process. The rows are those of "Built: SE1 to SE6".

| Data left by the last run | Real start: without | before | now | Again: without | before | now |
|---|---|---|---|---|---|---|
| Nothing, 0.4 MB | 242 | 256 | 259 | 4.3 | 7.2 | 6.5 |
| 20,000 rows, 12 MB | 242 | 247 | 252 | 3.6 | 5.9 | 5.3 |
| 200,000 rows, 116 MB | 234 | 255 | 255 | 3.6 | 5.8 | 5.2 |
| Nothing, the app was ended, all in a 0.4 MB `-wal` | 242 | 249 | 251 | 3.1 | 7.6 | 5.0 |
| The app was ended with 12 MB in the `-wal` | 251 | 287 | 266 | 9.2 | 39.1 | 16.8 |
| The app was ended with 116 MB in the `-wal` | 437 | 936 | 546 | 92 | 621 | 183 |

At a normal start the amendment costs nothing that stands out from the spread between runs (some 10 to 20 ms):
`open()` still adds 9 to 21 ms. After an ended app it saves the time in which the opener wrote the `-wal` back.

Options rejected:

- **Copy the `-wal` aside before Room opens.** Every start after an ended app reads and writes the whole `-wal` once
  more, and there is one more file with health data to put into the ZIP and to delete with "Start fresh".
- **Refuse by a read-only check of our own before Room.** It repeats Room's checks of tables and version, and Room's own
  refusals would still change the files.
- **Leave it.** The copy would lack those writes in the cases above.

**For the owner to know: a damaged `-wal` beside a healthy database is not refused at all.** The app opens without the
writes from the damage on, up to all that the `-wal` held, and nothing says so. SQLite itself works that way, with or
without this ADR, and nothing here changes it. The attempt leaves that `-wal` alone, but Koin's database, which opens
next, deletes or overwrites it.

## Built: SE8, 2026-12-23

The app starts through `DataOpening`, and Koin's database has the gate around its driver (`DataModule.gate`). At this
stage the start error was still the one screen with one message and "Try again", and nothing called the copy or the
reset.

**Who makes an attempt.** `StartupSettings.start()`, called when Koin has started, makes the first one. `StartFollower`
waits for its answer and makes the next ones, after the pause or at "Try again". If both made the first, a refused start
would be tried twice in a row, and a file that is in use would be waited for twice as long.

**Every reader that starts before the host,** listed from the code. Each reads through one function, `whenOpen`:

| Reader | Started by | Waits in |
|---|---|---|
| The language | `StartupSettings` | `LanguageSetting.follow`; the device's language is followed meanwhile |
| The theme, the motion, the display size | `StartupSettings`, and `FlaremapTheme` under the app | Each setting's `modes()` |
| The logging switch | The root | `LoggingSwitch.follow`. After a refusal the choice is unknown at once: lines are dropped, a crash is still recorded |
| Masking | The root | `MaskingSwitch.follow` |
| The undo offer | The root | `UndoOfferOnPersonSwitch.follow` |
| The start | The root | `StartFollower`: the first start is the one read when the data opened, and `observeStart()` is followed after it |

These also start before the host and read none of the app's data: the crash hook, the shell's Store, the crash
offer's Store (built with the Logs screen, 2026-12-23: it reads the crash record, a file beside the logs, not in the
database, and `CrashReports.pending()` waits for the logging choice, so after a refusal it waits until the data opens;
its dialog is drawn only over Today, never over onboarding or the start error), the saved back stack, the singles made
when Koin starts (device lock, file export, haptics and masking on Android, the file export on iOS, which empties its
temporary folder), and the desktop window's title. Every other read belongs to a screen's ViewModel, or to an answer
the user asked for, and comes after the start is decided.

**What differs from decision 1:**

- **`StartupSettings.isReady` stays false after `Refused`** and does not count the settings as read. The follower
  decides the start only once they are read, so the root needs one state: the logo while `Reading`, the start error
  while `Failed`, the app when `Decided`. That gives S1072 and S1084 without a second signal.
- **No setting's follower is under the start error.** It has a root of its own (`StartErrorProvider`) with the device's
  language and reduced motion, the System theme and the Automatic size. So it keeps its look while the settings are read
  after a late open, and the app after it is composed anew, starting from what was just read.
- **A SQLite library that does not load no longer throws** (S1111). Each platform names its loader's failure
  (`NativeLibraryLoad`, KMP-02), and the answer is `Refused(LibraryNotLoaded)`, a cause of its own. With readers that
  wait, a throw would have left the logo up for good on the desktop. On Android the app would still have closed. The
  user now sees the start error, as for every other cause. It is not `NotKnown`, because that one offers "Start
  fresh", and the data may be whole. What the start error says and offers for it is built as a proposal (S1113, S1185)
  and is open question 1 in the plan.
- **The gate's count is public,** as `DataGate`, so that a test of `:composeApp` can read it.

**The first start is as old as the open.** A person stored after the data opened and before the root is shown would not
be seen by the first start. No code can do that today: nothing stores a person outside a screen. The app's tests did,
and now start the app again after they have stored one.

**The cost of a healthy start,** measured on the JVM with the app's real graph, from the moment Koin has started until
the four settings are read and the start is decided, without a window. "Before" is main without SE8, "now" is SE8, over
the same small file (a new app's, in onboarding), in turns in random order: 40 new processes each for a real start, and
20 more starts in each of them for a warm one. Median, with the least and the most, in ms:

| | Before | Now |
|---|---|---|
| Real start, new process | 244 (176 to 496) | 240 (174 to 695) |
| Again in the same process | 8.0 (4.7 to 30) | 10.1 (6.4 to 52) |

The second open costs about 2 ms. At a real start that does not stand out from the spread, which is wide because the
machine was in use. That does not contradict the 9 to 21 ms that `open()` adds in the section above: those were read
with the opener and the database alone, and a difference of that size would be lost in this spread. The first frame
does not change language or theme at a healthy start or after a late open: a test records every frame the root draws,
with Arabic and the dark theme stored (`AppDataStartTest`).

**The library's failure, seen for real:** with the bundled SQLite pointed at an empty folder, both starts in one
process ended in the start error with `LibraryNotLoaded`, and no file was made.

## Built: SE9, 2026-12-23

The Store of decision 3, with its contract, Reducer, Processor and policy. The tables per cause, intent, partial and
answer are in the plan, under "Start error". SE10 drew its screen.

**What differs from decision 3:**

- **The Store follows `StartFollower` itself,** as a start intent, in place of being told by the root. It begins with
  the cause the follower has at that moment, so a Store that is first asked for when the error is shown has a cause in
  its first State.
- **"Try again" waits for an attempt.** `StartFollower.tryAgainNow()` answers once the next attempt has ended, with the
  cause already shown, so the button is busy for as long as something is tried. After `Done` the delete uses it too.
  When the data opened, what is busy stays so until the error is left (S1084).
- **State had no report sheet yet.** It came with SE11, with `ProblemReports.ofFailure` and `ReportMail` (ADR 0008).
  That report is all in the email's body, so the desktop saves no file for it.
- **The Reducer decides whether the copy or the delete begins** (S1114, S1116). The prompt can stand beside the app,
  and what was done there may not be in the State yet when the unlock answers. So the Processor sends that the work
  starts, lets the Reducer run, and touches the files only if the State then says that it began. The question's taps
  are `Concurrent`, not `Ordered`: each is one partial, sent at once.
- **A "Cancel" counts when it is given, not when the State shows it** (2026-12-23, before the screen). The Reducer's
  rule alone left a race: a "Cancel" that was given but not reduced could lose to the unlock's answer, unless the main
  thread ran its work in the order it came. `StartErrorStore.dispatch` now lets `StartFreshConfirmation` hear each
  intent on the caller's thread, before anything is launched: "Cancel" and a cleared box withdraw the confirmation,
  and "Delete everything" carries the number of the one it was given under. The Processor asks right before
  `startFresh()` whether that one still stands, and whether the follower's cause of that moment offers it; no
  suspension lies between the question and the call. No partial has to win a race. It is not a second State (MVI-01):
  it draws nothing and can only stop a delete that the Reducer accepts, which stays the second line. The number in the
  intent is no snapshot of the State (MVI-09), but says which confirmation is meant. "Save a copy" asks the follower
  for the cause of the moment too; closing the question does not withdraw a copy.
- **A delete that was accepted while an attempt to open the data runs** waits for that attempt. What happens after it
  is the amendment below.

## Amendment of 2026-12-23: a delete that is not sure deletes and promises nothing

An integrator's choice, not the owner's decision; for the owner to review (S1119, S1184, S1189, S1190, S1193). The
questions on this one path that cannot be undone are open with the owner (plan, "Open questions about the start error",
2 to 11). Until the owner answers, each is built in the direction that can be loosened later.

- **The delete looks at the cause once a running attempt has ended.** `DataReset.startFresh(mayDelete)` asks, under the
  lock and before the marker is written, whether data that is refused for the cause of that moment may be deleted. If
  not, the answer is the new `ResetResult.NotOffered`: nothing is deleted, no marker is left, the question closes and
  the screen shows the new cause. Before, only data that opened stopped a delete that had been accepted; data that is
  whole but in use, on a full disk or from a newer version was deleted. Data that was never tried is not deleted either.
  The table of causes stays in the app module; the reset is only given it.
- **A change of the cause takes the confirmation back** (S1189, added with the screen). An unlock that was asked before
  the cause changed never deletes, whatever the user did to the question since: "Delete everything" is pressed again,
  under the cause that is shown then. A question that the new cause offers too stays open with its box ticked.
  `StartFollower`, which alone sets the cause, counts its changes where it makes them (`causeChanges`), and the number
  of a confirmation has that count in it, so no order of the main thread matters, and a cause that came and went before
  the State showed it counts too. "Delete everything" pressed while the screen still shows an earlier cause confirms
  nothing. For a delete that waits for an attempt, `mayDelete` allows only the cause it was confirmed under, so also
  another cause that offers "Start fresh" stops it.
- **A pending delete is a cause of its own, `ResetPending`** (S1193, added with the screen). It was `NotKnown`, so once
  "Couldn't finish deleting" was closed the app forgot that the data was not kept: "Start fresh" asked its question
  with "Cancel" again, and "Save a copy" was offered though it can only fail. Now each attempt that cannot finish the
  delete answers `Refused(ResetPending)`, from the marker, also at a later start. The classifier never gives it.
  After `Unfinished` the app makes that attempt at once and not up to 5 seconds later, so the cause is known when the
  question says it. "Start fresh" is offered for it and opens as "Couldn't finish deleting", without a box, because
  the delete was confirmed before it began; the unlock is asked. "Save a copy" is not offered. When the delete has
  finished, that question closes. Rejected: a flag beside the cause in `Refused`, which every reader of the cause would
  have to remember.
- **A delete that breaks in a way nobody foresaw promises nothing.** Decision 4's "Flaremap will finish deleting by
  itself" is true only once the marker is written, and after such a failure the app does not know that. It says
  "Couldn't delete everything" and "Some of your data may still be on this device. Try again.", with "Try again" and
  "Cancel". `Unfinished`, where the marker is known to be there, keeps decision 4's words.

**Where what was built differs from what the owner accepted.** Each is open with the owner, in the plan's list:

- Decision 1 closes the probe's connection before Room opens the file, and gives up after one try. As built it stays
  open, and data that is in use is tried twice, so that error shows after 7.5 s and not after 3.7 s (S1110; question
  19).
- Decision 1 leaves a SQLite library that does not load to the platform. As built it is a start error of its own
  (S1111; question 1).
- Decision 1 showed the general error while a delete is pending. As built that is a cause of its own (S1193; questions 9
  to 11).
- Decision 6 has a running delete finish before the app opens or reads again (the owner's answer 5). As built that holds from
  the moment the delete has the lock. One that was confirmed but still waits for an attempt to open the data counts as
  not begun, and a new cause stops it (S1184, S1189; questions 3 and 4).
- Decision 4 and the approved page (its section 10) have "Start fresh" empty the iOS export folder. As built it does not
  (S1197; question 17).

## Built: SE10 and SE11, 2026-12-23

The screen, the question "Start fresh?" and "Report a problem", drawn from the draft of 2026-12-22. Where the parts of
the design system differ from its frames is listed in the plan (UI-13).

- **The root asks Koin for `StartErrorStore` only where it shows the error,** so its first State has the cause. It is
  one for the app: the next time the error shows it is the same Store, which began again when the data had opened.
- **The report is built once, when the sheet opens,** from `DataOpening`'s refusal of that moment, by the masking
  builder of ADR 0008. State has only the masked email, and that same value is shown, copied and sent. It stays as it
  is if the cause changes while it is open (S1187), and goes when the data opens.
- **The question and the sheet are never open together.** The Reducer opens neither over the other.
- **The unlock's reasons moved to `StartErrorUnlock` and the email to `StartErrorReports`,** so the Processor keeps to
  the number of parameters the project allows. No other pattern is new.
- **SE12 was built with them:** "Update the app" shows the card "Not built yet" and opens nothing (plan, U1).

## What was built, in one place

**The causes.** `DataOpening` answers with one of seven. The buttons, the filled one first:

| Cause | Where it comes from | Buttons | "Start fresh" |
|---|---|---|---|
| `Damaged` | The classifier: 11, 26 | Save a copy, Report a problem | Yes |
| `NewerVersion` | The probe | Update the app, Save a copy, Report a problem | No |
| `NoSpace` | The classifier: 13 | Try again, Report a problem, Save a copy | No |
| `InUse` | The classifier: 5, after two tries | Try again, Report a problem | No |
| `LibraryNotLoaded` (S1111, S1113) | The platform cannot load SQLite | Try again, Report a problem, Save a copy | No |
| `ResetPending` (S1193) | The marker of a delete that has not finished | Try again, Report a problem | Yes, as "Couldn't finish deleting" |
| `NotKnown` | Everything else | Try again, Report a problem, Save a copy | Yes |

"Save a copy" is left out on a device where no file can be saved (S1115).

**"Start fresh" deletes only when all of these hold:**

1. The question is open and its box is ticked. While an earlier delete is pending there is no box, because that delete
   was confirmed before it began.
2. "Delete everything" (or "Try again" in the question) was pressed under the cause that is the present one.
3. The device's own unlock succeeded, where the device has one the app can use. It is asked at every try (owner,
   2026-12-21).
4. Since the press nothing took it back: no "Cancel" or other close, no cleared box, no change of the cause, not even
   one that was undone (S1114, S1189).
5. When the delete gets the lock the data is not open and is still refused for that cause (S1184).

If one fails nothing is deleted. The screen says so only where something went wrong, not where the user took it back.

**What is promised:**

- Data that is open is never deleted. A delete that has begun runs to its end, at a later start if it must, and what it
  has left meanwhile is never opened, copied or shown as the user's data.
- "Nothing was deleted" and "Couldn't finish deleting" are said only when the app knows it. When it does not know how
  far a delete had come it says "Couldn't delete everything" and promises nothing (S1119).
- A delete that has not finished is tried again at once, every 5 seconds and at every later start, without the user.

**What is not promised:**

- **When, or that, such a delete finishes.** While another program holds a file it cannot, although the text says
  "Flaremap will finish deleting by itself", and the screen does not say why (question 11 in the plan).
- **That "Couldn't finish deleting" is seen.** The app tries again at once, so if that works the user goes straight to
  onboarding.
- That a press is answered. One that was taken back, or that came while an earlier unlock prompt was still open, ends
  without a word (S1189, S1194).
- That deleted bytes cannot be recovered from the disk, or the order on the disk when the power fails.

## Not verified

What a person can check is in `docs/UNVERIFIED.md`, "The start error", with steps. In short:

- Of "What the libraries do": that Room sets the journal mode before it reads the version (item 5) and that a closed
  instance cannot be opened again (item 8) were not run. Item 10 was run on Windows only, with the library pointed at an
  empty folder. Nothing was run on macOS, Linux, Android or iOS.
- That an Android device throws the same message text. Android's exception is the framework's class, built by the same
  JNI code; common tests do not run as Android tests.
- That a confirmed copy or delete always begins. The Processor gives the Reducer one turn and then reads the State, so
  this needs the main dispatcher to run its work first in, first out (`Dispatchers.Main` on Android's Looper, on the
  iOS main queue and on Swing's event thread). Shown on the JVM's test dispatcher only. In another order nothing is
  copied or deleted. A copy is asked for again with its button; for a delete the question may have closed, so the user
  opens it and ticks its box again.
- That a full disk gives code 13 at an open on each platform, and not an I/O error (10), which is `NotKnown`.
- The cost of the two opens on a phone. SE8 was measured on the JVM only.
- What a refusal does to the files on Android, iOS, macOS and Linux, and the journal mode TRUNCATE on a real Android
  phone that is low on memory.
- That what "Start fresh" deleted is gone from the disk in the order it was deleted when the power fails: the marker and
  the deletes are not flushed.
- A file that another program really holds, and a start with a marker left behind. The tests put a folder in the place
  of the held file.
- The screen itself: nobody has looked at it on a phone or in a desktop window, nor used it with a real keyboard or a
  screen reader.
- Every platform's save dialog, unlock prompt and email app from this screen, and everything on iOS (PROC-05).

## Answers, 2026-12-22

Given by the coordinator. Only the library is the owner's own answer; the others are integrator's choices, logged for
the owner to review.

| # | Question | Answer |
|---|---|---|
| 0 | The draft says extended result codes are off | Corrected in the page's sentence and in `REVIEW.md`, with a dated note. The causes shown do not change |
| 1 | When "Couldn't confirm it's you" shows | S783 stands: a failed unlock is a cancel. The card shows only when the prompt cannot be shown. With no usable lock the copy and the delete go on unasked (S1079, S1080) |
| 2 | "Cancel" after a delete that did not finish | The app finishes the delete by itself; the dialog says so and has "Close" (S1081; decision 4) |
| 3 | A second Flaremap on one computer | Recorded as a plan item, not solved here (S1082) |
| 4 | iOS with no free space | "Save a copy" stays; it fails with "Couldn't save the copy" until space is freed, because iOS writes the file to its temporary folder first (S1083) |
| 5 | `kotlinx-io-core` 0.9.3 in `core:data` | Approved by the owner, 2026-12-22, as an `implementation` dependency; it already ships in the app |

## Integrator's choices

S1070 to S1089, S1110 to S1119 and S1184 to S1197, in `docs/DECISIONS-TO-REVIEW.md`, each for the owner to review.

## Consequences

- No new artifact: `core:data` uses `kotlinx-io-core` 0.9.3, which the app already ships (owner, 2026-12-22).
- `core:data` gains one package and three public interfaces (as built five, with `DataGate` and `NativeLibraryLoad`);
  `UnlockGate` gains one member; `ZipEntry` gains a kind.
- The app's start gains one step before the settings are read: a probe and a short-lived open, then Koin's own.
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
