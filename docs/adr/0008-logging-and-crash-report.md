# 0008: Logging and the crash report

- Status: Accepted for Kermit 2.2.0 and `kermit-io` 2.2.0 behind `core:logging`, a redacted rolling
  local log that is on by default with a Settings switch, a crash leading to a previewed GitHub
  issue, no Firebase now and none on desktop. Proposed for the contract. The issue page and its repository name are
  replaced by an email (below, "Amended for the logs screen", 2026-12-22). Accepted on 2026-11-25: an early crash is
  recorded locally regardless of the setting (plan, D16). Amended by the owner on 2026-11-28 (below,
  "Amended in C14"): exception messages are kept with emails and numbers masked, `CrashRecorder` is
  added and `issueUrl` moves to its own class.
- Date: 2026-11-25; amended 2026-11-28 and 2026-12-22
- Rules: SEC-01, SEC-02, ARCH-02, ARCH-03, ARCH-04, KT-02, KT-03, KT-04, KT-05, KT-07.

## Context

Checked on 2026-11-25 (Kermit documentation, published sources and module metadata):

- `kermit-io` publishes Android, JVM and iOS. `RollingFileLogWriter` takes a file name, a
  `kotlinx.io` path, a roll size and a file count. It writes through one background coroutine,
  drops messages on an IO failure and has no flush or close.
- A `Logger` can be built from a config with explicit writers; no global logger is required.
- Kermit has no generic uncaught-exception hook.
- `kermit-io` brings `kotlinx-io-core` 0.8.0 and `kotlinx-datetime` 0.7.0 into the app. Measured in
  C14: with the approved `kotlinx-io-core` 0.9.3 declared, it resolves to 0.9.3 on JVM, Android and
  iOS, and the real writer writes on the JVM; rolling to a second file is not exercised (see the plan,
  section 3 notes).
- `kermit-test` is experimental.

## Decision

```kotlin
public interface LogEvent { public val name: String }    // implemented only by enums

public interface AppLogger {
    public fun debug(tag: LogTag, event: LogEvent, id: Long? = null)
    public fun info(tag: LogTag, event: LogEvent, id: Long? = null)
    public fun warn(tag: LogTag, event: LogEvent, cause: Throwable? = null, id: Long? = null)
    public fun error(tag: LogTag, event: LogEvent, cause: Throwable? = null, id: Long? = null)
}

public interface LogControl {
    public fun setEnabled(enabled: Boolean)   // the stored choice is known
    public fun settingUnreadable()            // the read failed; the choice stays unknown
}

public interface LogArchive {
    public suspend fun read(): Outcome<String>
    public suspend fun clear(): Outcome<Unit>
}

public interface CrashReports {
    public suspend fun pending(): Outcome<CrashReport?>   // the last run's crash, if any
    public suspend fun dismiss(): Outcome<Unit>
}

public interface CrashRecorder {                            // called by the crash handler (C16)
    public fun record(throwable: Throwable): Outcome<Unit>
}

public interface ThrowableFrames {                          // implemented per platform in :composeApp
    public fun of(throwable: Throwable): List<String>
}

public interface CrashReportBuilder {                       // C34 step 24, for the debug banner
    public fun reportOf(throwable: Throwable): CrashReport
}

public class CrashIssueLink(repository: String) {           // not in Koin until D10
    public fun issueUrl(report: CrashReport): String
}
```

As built in C14; the first version of this block had `issueUrl` in `CrashReports` and no
`CrashRecorder` or `ThrowableFrames`. `CrashReportBuilder` came in C34 (ADR 0010, decision 3): it
builds the masked report whatever the logging setting, and `MarkerCrashStore` builds its record
through it.

- `LogTag` is an enum of fixed areas (`App`, `Navigation`, `Data`, `Store`), extended when a module
  needs one. `CrashReport` is a data class: time, app version, platform name and a list of
  `ExceptionRecord` (type, masked message, stack frames), the throwable first and then its causes.
  `LogTag` carries no text; the only text a `CrashReport` takes from outside the app's code is
  exception messages, masked (amended 2026-11-28).
- Kermit types appear only inside `core:logging` (SEC-01).
- Redaction is structural for what callers write: there is no `String` parameter anywhere in the
  logging API. An event is an enum constant declared by the calling module (a Konsist rule requires
  every `LogEvent` implementer to be an enum) and the only value is a numeric id. A `Throwable` and
  each of its causes are written as class name, message with emails and numbers masked, and stack
  frames (amended 2026-11-28; the first decision dropped the message).
- Redaction tests feed marker emails and numbers through exception and cause messages, then assert
  they are absent from the log file, the crash marker, the report text and the issue address, and
  that the masked message is present.
- The rolling writer keeps a few small files under `AppDirectories.logs`.
- The crash handler is installed by `:composeApp` in each platform source set. It writes the crash
  synchronously to its own marker file, because the rolling writer cannot be flushed. On the next
  start `CrashReports.pending()` returns it.
- `issueUrl` builds a prefilled "new issue" address for the configured repository, truncated to a
  safe length. Nothing is sent; the user sees the text first and submits it in the browser.
- Opening the address is a platform capability with a "not available" result (ARCH-02), added with
  the screen that shows the preview.
- `LogControl` is driven by `:composeApp` from the stored setting, so `core:logging` does not depend on
  `core:data`. The logger has three states:

  | State | Entered by | Log lines | A crash |
  |---|---|---|---|
  | Unknown | Start of every run | Held in a memory buffer capped at 200 entries (oldest dropped); nothing is written | Writes the single early-crash record |
  | Unknown, setting unreadable | `settingUnreadable()`, after a failed read | Buffer discarded; later lines dropped for the run | Writes the single early-crash record |
  | On | `setEnabled(true)` | Buffer flushed to the file, then written through | Writes the record |
  | Off | `setEnabled(false)` | Buffer discarded; later lines dropped | Writes nothing |

  An unreadable setting is not treated as "off": the user's choice is still unknown, so only log
  lines fail closed. Nothing is kept without a bound. A user who switched logging off never has a
  log line of a start written to disk. Tests cover every row.
- Crash records (owner decision D16):
  - The record is redacted and there is at most one; a newer crash replaces it. It stays on the
    device.
  - At the next launch, once the setting is known: if it is off, the record is deleted without a
    prompt and `pending()` returns nothing; if it is on, the record is offered for reporting.
  - If the setting cannot be read at that launch, the single record is kept and nothing is offered
    until a launch where it can be read. Accepted by the owner on 2026-11-25.
- Coverage is deliberately limited (owner, 2026-11-25). The handler catches uncaught Kotlin and
  Java exceptions (Kotlin exceptions on iOS). Native crashes, Swift and signal crashes, ANRs,
  system kills and some out-of-memory failures are not caught. A launch marker and Android exit
  reasons were declined for now; revisit if needed.
- Residual, accepted by the owner: a user who switched logging off can have one redacted crash
  record on disk from an early crash until the next launch.
- A reporting SDK added later is never active before consent, so never on a first run.
- Tests: an early-crash record is written while the state is unknown, including after a failed
  read; it is deleted unseen when the setting is off and offered when it is on; none is written
  when the setting is known to be off; its messages are masked.

## Amended in C14 (owner, 2026-11-28)

Exception messages:

- Logs and crash records keep exception messages, and every message goes through a masker before
  it is written. Only messages are masked: the frames, the ids, the times, the app version and the
  platform are not, so line numbers stay. The report text masks the messages again, so a
  `CrashReport` built anywhere shows none.
- Why, in the owner's words (Q2, 2026-11-28): "I'm not sure we will have user data logged anyway
  so lets just keep them? and mask only emails, numbers and names".
- Patterns, applied in this order (`MessageMasker`), to each message after it is cut to 2000
  characters (with a "[message truncated]" note):
  1. Email: each `@` with at least one character other than whitespace, `@`, `<` and `>` directly
     before and after it; that whole run on both sides becomes `<email>`. Deliberately broad:
     `name@host`, `Type@1f2e` and touching punctuation are masked too. Found by a linear scan from
     each `@`, not a regular expression, because the expression backtracked badly on one long token
     (seconds at 50 000 characters) and the masker runs on the crash path.
  2. Number: each run of characters in a Unicode number category (decimal digits of every script
     in the Basic Multilingual Plane, ASCII and Arabic-Indic included, letter numbers such as Roman
     numerals, and other numbers such as superscripts and fractions) becomes `<number>`. Digits
     outside that plane, such as the mathematical bold digits, are written as surrogate pairs and are
     not masked: common Kotlin has no code-point category API. Read character by character with the
     standard library's character categories, not with `\d`, whose meaning differs between
     platforms. Separators stay: `72.5` becomes `<number>.<number>`.

  Neither replacement contains a character that either pattern matches, so masking twice gives the
  same text (tested).
- Names: the owner asked for names to be masked too. Pattern masking cannot deliver that: a name
  has no form that sets it apart from any other word in a message (a pattern for capitalised words
  would also mask type names, and miss names written in lower case or in Arabic). Names are therefore
  kept; the owner accepted the gap (Q2, 2026-11-28). A reviewer item in `UNVERIFIED.md` covers it,
  and a test pins that a name in a message is kept.
- Options rejected (Q2, 2026-11-28): frames only (the first decision) and scrubbing everything.
  Free text written by callers stays rejected, as below.

Contract and behaviour as built (assumptions this ADR did not settle are marked for the owner,
PROC-01):

- `CrashRecorder.record(throwable)` is new and public: it writes the record synchronously when the
  state is unknown, unreadable or on, and returns `Outcome.Failure(AppError.Storage)` instead of
  throwing on a file-system failure. `issueUrl` moved to `CrashIssueLink`, which takes the
  repository (`owner/name`, checked) in its constructor and is not a Koin definition until D10 is
  decided; it is covered by tests only.
- `ThrowableFrames` is the platform seam for stack frames (KMP-02), because common Kotlin has no
  frames API. The platform classes are in `:composeApp` from C15; C14 tests use a fake. On iOS,
  `Throwable.getStackTrace()` needs `kotlin.experimental.ExperimentalNativeApi`. The owner approved
  `-opt-in=kotlin.experimental.ExperimentalNativeApi` on 2026-11-28 for the iOS compilations of
  `flaremap.composeApp` only, set in that convention plugin (KT-02 allows compiler-argument opt-ins
  only in convention plugins); it is added in C15, where the iOS class is written.
- Kermit is given formatted text only, never a `Throwable`: its writer appends
  `throwable.stackTraceToString()`, which holds every message unmasked (a planted change that
  passed the throwable failed the redaction test).
- Thread safety: the state is one immutable value swapped with `MutableStateFlow`'s atomic
  updates (`kotlinx-coroutines-core`, already a dependency). The standard library's common atomics
  need `ExperimentalAtomicApi` on Kotlin 2.4.21 (KT-02), and common Kotlin has no lock.
- Kermit's writer, its thread and the logs directory are created on the first line that passes
  the gate, so a run that never switches logging on touches no file (tested for unknown,
  unreadable and off). If the directory cannot be created, the sink drops every line for the run
  instead of throwing, so logging never makes a caller fail (ARCH-03); the crash recorder then
  returns `AppError.Storage`.
- `LogArchive.read()` returns `app-2.log`, `app-1.log` and `app.log` in that order (oldest line
  first). `clear()` truncates each file instead of deleting it: Kermit keeps the current file open in
  append mode and never closes it, so on Windows it cannot be deleted while the writer lives. A test
  clears under a live writer on this host and sees the next line start the file with no gap.
- Files: rolling at 256 KiB, three files kept (below 1 MiB); the crash marker is `crash.txt` under
  `AppDirectories.logs`, written to `crash.tmp` and moved over it, so a newer crash replaces the
  older one whole. The marker is a fixed, line-based `key value` format with escaped line breaks,
  written by hand because no serialization format is approved. A marker that does not parse makes
  `pending()` return `AppError.Invalid`; it stays until `dismiss()` (ARCH-04).
- Assumptions for the owner: `setEnabled` may move between on and off at any time, also after an
  unreadable setting; `settingUnreadable()` after the choice is known changes nothing; `pending()`
  waits until the choice is decided; a line logged while the buffer is being written may reach
  the file before older buffered lines; after `setEnabled(false)` returns, a line can still reach
  the file from a call that had already seen the state on, or from a buffer flush still in
  progress; a line is built (messages masked) only when the state is unknown or on; buffered lines get Kermit's timestamp when they are
  written, not when they were logged; only the cause chain is recorded, at most 10 throwables
  and 64 frames each, without suppressed exceptions; the issue address is at most 6000
  characters, cut between characters with a "[report truncated]" note.

## Wired in C15

- `:composeApp` lists `LoggingModule` and `DataModule`, so the compile-time graph check covers both on every
  target. `ThrowableFrames` has one scanned class per platform source set: JVM and Android give
  `StackTraceElement.toString()` per frame, iOS gives `Throwable.getStackTrace()`. The approved
  `-opt-in=kotlin.experimental.ExperimentalNativeApi` is set by `flaremap.composeApp` on the iOS source sets of that
  module only, as `languageSettings.optIn`, not on the targets, because the shared `iosMain` metadata compilation needs
  it too (removing it fails both; KT-02 allows compiler-argument opt-ins in convention plugins only).
- `LoggingSwitch` drives `LogControl` from `SettingKey.LoggingEnabled`: not set or `true` is on, `false` is off, and a
  failed read or any other stored text is `settingUnreadable()`. It collects the setting's flow, so a later change
  is applied; after a failure the flow ends and nothing changes until the effect starts again.
- It runs in a `LaunchedEffect` of `App()`, because there is no application scope before C30 (KT-05). Until the root
  is composed the state is unknown, so lines wait in the bounded buffer.
- Tests (`LoggingSwitchTest`, `:composeApp` common tests, run on the JVM): the real logging graph over a new test
  directory and a fake `SettingsStore`; a line is logged before and after the read, and the logs directory, which the
  sink creates synchronously on the first admitted line, must not exist for off, a failed read, an unknown text, and
  off followed by a failure; it must exist for on and for not set. On followed by a failure keeps writing: a line
  logged after the failure reaches the file (planted: a failure mapped to off failed it). Planted: mapping off, the failure and the unknown
  text to on failed four tests; mapping on and not set to off failed the other two.
- The start itself (`AppLoggingStartTest`): the started app over test directories and the real Room store, with the
  choice awaited through `CrashReports.pending()`; with the setting never stored a line creates the logs directory,
  with `false` stored first it does not. Planted: removing the `LaunchedEffect` failed both.
- Assumptions for the owner (PROC-01): the stored texts `true` and `false`; an unknown text treated as unreadable
  (ARCH-04); the switch running while the root is shown, so an Android process that never shows an activity stays
  unknown (lines buffered, a crash recorded); and the effect starting again when the root is composed again (an
  Android activity recreated), which reads the setting again, so an unreadable setting can become on or off within one
  process, as `LogGate` allows.

## Done in C16

- `CrashHook` (internal, `:composeApp` common code) has one scanned class per platform source set, each an adapter
  over the platform's hook that takes `CrashRecorder` in its constructor (KMP-02, DI-02): `DesktopCrashHook` and
  `AndroidCrashHook` set the default uncaught-exception handler of the process's threads, `IosCrashHook` sets
  Kotlin/Native's unhandled-exception hook. `startAppKoin` installs it straight after `startKoin`, so the three
  entries (desktop `main`, Android `FlaremapApplication`, the iOS app's `init`) get it without a change of their own.
- Each handler records synchronously and then, in a `finally`, hands the crash on to the handler set before it; on
  Android that is the platform's, which shows the crash and ends the process. There is no `catch`: a storage failure
  comes back as `Outcome.Failure` and is dropped, because the record is the only report; an
  exception thrown inside the recorder (a programming error) still reaches the previous handler, then leaves the
  handler; on Android and iOS the previous handler has ended the process by then, on the JVM the thread ends with it
  (what the JVM writes about it to the process's own standard error is unverified; Gradle captured nothing). This
  departs from "never throw from the handler". Having no `catch` is a choice, not a KT-04 constraint (KT-04 allows a
  broad catch that rethrows `CancellationException`): it lets `Error`s through as well, and nothing is swallowed. The
  alternative, catching and adding the recorder's exception to the crash as suppressed, is left to the owner.
- iOS: with no hook set before, the hook ends the app with `terminateWithUnhandledException`, as the standard library
  recommends for hooks that end the app, because a set hook is "in full control of how to process an unhandled
  exception and proceed further" (its documentation), so ending the app is left to it. `setUnhandledExceptionHook`,
  `getUnhandledExceptionHook` and `terminateWithUnhandledException` need only `ExperimentalNativeApi`, already opted
  in for this module's iOS source sets (C15); both iOS targets and the shared iOS metadata compile, nothing is linked
  or run.
- Since the crash recorder needs `BuildInfo`, every start now resolves it, with the frames, the logs path and the
  logging gate. Nothing is created on disk until a crash is recorded or a log line is admitted.
- Tests (`DesktopCrashHookTest`, `jvmTest`): the started test application (`TestDirectories`, never the user's
  directories), its hook installed through the same `installCrashHook`, and a real uncaught exception on a thread of
  its own, with a test handler set before the hook and the original restored afterwards. An exception and its cause
  carrying an email and a number are recorded while the choice is unknown, after a failed read and with logging on;
  the marker exists when the previous handler is called and holds the masked messages and neither value. In the same
  run (a second process cannot see the first one's test directory), a record written while unknown is deleted unseen
  once the setting is off and kept, unoffered, while it cannot be read. Once logging is on, `pending()` offers the
  report with the platform `Desktop`, both types and a first frame in the test class with its line number, and neither
  the report text nor the issue address holds either value. With logging off nothing is written; a logs directory that
  cannot be made and a recorder that throws still hand the crash on, once. Planted, each reverted: not recording
  failed the three record tests; not handing on failed all six tests written by then; handing on before recording
  failed the three record tests; recording without the `finally` failed the throwing-recorder test; recording while
  off failed the off test; keeping the record when off and deleting it when unreadable each failed its next-run test;
  an `installCrashHook` that does not install failed the three record tests; desktop frames that carry the message
  failed the three record tests.
- Assumptions for the owner (PROC-01): a crash while Koin starts, or on Android before `Application.onCreate`, is not
  recorded, because the recorder does not exist yet. On a plain desktop JVM no handler is set before the hook, so the
  JVM's own "Exception in thread" trace on the console no longer appears; the app cannot print it itself without
  writing unmasked messages (SEC-01), so it stays silent (recommended; the record is there), while Android and
  iOS still hand the crash to the platform's own reporting. An exception on the desktop's event thread is recorded,
  and AWT keeps the thread, so the window may stay open after the record (superseded below for crashes inside the
  Compose window). Changed with C29 (main-session decision, C29 review): in a debug build (`BuildInfo.isDebug`) `DesktopCrashHook` ends the process with status 1 after the record and
  the previous handler, so a crash is fatal and visible; a release build keeps the behaviour above. Since the owner's
  change of 2026-12-02 ("never to crash"; ADR 0003, MVI-08) the Store never rethrows in the app (fail fast is for tests
  only), so the debug exit covered only crashes from elsewhere. Removed by the owner's answer of 2026-12-02 ("record,
  keep running, banner"; plan, section 0, item 13): `DesktopCrashHook` records the crash and calls the previous handler,
  and the hook itself never ends the process in any build. A crash inside the Compose window still goes through Compose's default `WindowExceptionHandlerFactory`, in every build: it shows an error dialog with the raw message, closes the window, and the app exits through `exitApplication`, so a window crash still closes the app until
  the follow-up (plan, section 0, item 14) records it at the window root and keeps the window open. That follow-up is
  withdrawn (owner, 2026-12-03: "remove it totally lets just be same as mobile"; ADR 0010): no window exception
  handler is written, so a crash inside the Compose window shows Compose's dialog and the app closes, in every build,
  for good. The dialog's raw message is not masked. Asked "Today, without it, a crash inside the desktop window shows
  Compose's own error dialog with the raw error text (it may contain private details), then closes the app. Phones
  just close. Which?", the owner answered "Keep Compose's dialog"; SEC-01 names that dialog as its one exception.
  For the debug banner, `core:logging` gains a public seam that builds a masked `CrashReport` whatever the logging
  setting, and the banner's only sources are `DesktopCrashHook` and the Store failure reporter (ADR 0010).
  A visible error
  banner in debug builds is a follow-up too, designed in design brief step 20 (`docs/plans/2026-11-30-design-briefs.md`). `DesktopCrashHookTest.aDebugBuildKeepsRunningAfterACrash` crashes a thread with the
  started app in a debug build (`flaremap.debug=true`) and goes on; a planted `exitProcess` in debug builds ended the
  test JVM and failed the run. The start's own call of `installCrashHook`
  has no test, because it starts the graph over the user's real directories; it is a reviewer item in
  `UNVERIFIED.md`.

## Confirmed for the screens (owner, 2026-11-30; design review 16-b2, 07-b2)

The settings and onboarding designs drew a "Send crash reports" switch, off by default, which this
ADR does not have. The owner kept this ADR's model:

- The Settings screen builds the model above: a switch to keep the local log (on by default,
  `SettingKey.LoggingEnabled`), "Report a problem" with the redacted preview and the issue page, and
  the next-launch offer of a pending crash record when the log is on. Its title and copy are approved
  with the screen.
- No "Send crash reports" switch appears in Settings or in onboarding step 3 until the owner
  approves a reporting SDK. When one is approved, its switch sits on onboarding step 3 (phones only)
  and in Settings, and its line says who receives the reports and what they hold, after the owner
  has checked what the SDK collects (design review 07-b2; open until then).

## Amended for the logs screen (owner, 2026-12-13 and 2026-12-22)

Settings row 5 and the start error (ADR 0015) share the report. This amendment replaces the issue page of the
sections above; their contract keeps every other part.

**1. An email, not an issue page** (owner, 2026-12-13, S523). "Report a problem" opens an email draft to
`mohammad.a.ihraiz@gmail.com`, which the owner gave for this purpose. `CrashIssueLink` and its tests are removed, and
the repository name (open decision 5, plan X7) is no longer needed. Nothing is sent by the app: the user sends the
draft from their own mail app (SEC-02).

**2. File paths are masked** (owner, 2026-12-22, approved with the start error's draft). A path can hold the user's
name, which no pattern finds. `MessageMasker` gains a first pass, before emails and numbers, that turns a path into
`<path>`, so the log, the crash record and every report get it:

- A path starts at the start of a token (after the text's start, whitespace or one of `( [ < ' " = , :`) with a drive
  letter, a colon and a slash or backslash (`C:\`, `C:/`); two backslashes (`\\server`); `file:` or `content:`; `~/`;
  or a slash followed by a character other than whitespace and a slash (`/data/user/0/...`). `and/or` and `1/2` are
  not paths: the slash is not at a token's start.
- It ends with the last token on the same line that holds its separator (a backslash for a drive with a backslash and
  for `\\`, else a slash), less any of `) ] } > ' " , ; : .` at that token's end. So `C:\Users\Sara Ann Smith\x.db
  (Access is denied)` becomes `<path> (Access is denied)`. A name that is the last part of a path, with no separator
  after it, is kept (`C:\Users\Sara Ann` gives `<path> Ann`): the residual of names (above) applies.
- Each character is read at most twice, as in the email pass; `<path>` holds no character a pass matches, so masking
  twice gives the same text (tested). The report builder runs this pass, and only this one, over the log as read,
  because lines written before it existed are not masked; the number pass cannot run there, as it would take the
  times and line numbers.

**3. The report builder**, `ProblemReports` in `core:logging`, needs no database (ADR 0015 calls it the builder):

```kotlin
public data class ProblemReport(val to: String, val subject: String, val body: String, val attachment: ReportFile?)
public data class ReportFile(val name: String, val text: String)
public data class ReportFailure(val type: String, val message: String?, val frames: List<String>)

public interface ProblemReports {
    /** The start error's report: everything in the body, no attachment. */
    public fun ofFailure(problem: String, cause: String, failure: ReportFailure): ProblemReport
    /** Settings' report: the facts in the body; the log and the pending crash record attached. */
    public fun ofLog(log: String, crash: CrashReport?): ProblemReport
}
```

- The facts, in this order: "App: Flaremap 1.0 (build 1)", "Platform: Android 15", "Time: ..." (UTC). `BuildInfo`
  gains `buildNumber` and `systemVersion` for them; a desktop build has no build number and says none.
- A failure is its type, its message cut and masked, and at most 8 frames of the app's own code (frames naming
  `com.raddware.flaremap`), the throwable first and then its causes, as `CrashReport` lists them. The cause line is
  the caller's text, so `core:logging` does not see `core:data`'s causes. The report text is English, whatever the
  app's language, for the reader of the email.
- The body is at most 1,800 characters as a `mailto:` link writes it (each UTF-8 byte other than a letter, a digit and
  `- _ .` as `%XX`, `~` and `*` too, which some encoders keep), so the whole link stays under the 2,083 characters Windows opens: the message is cut first,
  never inside a surrogate pair, then frames are left out from the last. The attachment has no limit: the whole log (three files, under 768 KiB) and the crash
  record.
- **What the preview shows is what is sent.** The screen builds the report once into its state and sends that same
  value; nothing is read again at send. A log deleted or grown while the preview is open changes nothing that is sent.
  The text is held in memory only, never in saved state or an intent's extras.

**4. Opening the email**, `ReportMail` in `core:platform`, implemented per platform in `:composeApp`. It takes its own
`MailDraft`, so `core:platform` does not see `core:logging`; the screen maps the `ProblemReport` to it field by field:

```kotlin
public data class MailDraft(val to: String, val subject: String, val body: String, val attachment: MailFile?)
public data class MailFile(val name: String, val text: String)

public sealed interface MailResult {
    public data object Opened : MailResult         // a mail app or the share sheet opened; what followed is not known
    public data object Sent : MailResult           // sent or saved, or the sheet sent the file (iOS reports it)
    public data object NoMailApp : MailResult      // nothing on the device takes it (ARCH-02)
    public data object NotSaved : MailResult       // the attachment could not be written
    public data object Cancelled : MailResult      // the save dialog (desktop), composer or sheet (iOS) closed
}

public interface ReportMail {
    public val canShare: Boolean                                  // false on the desktop, which has no share sheet
    public suspend fun open(draft: MailDraft): MailResult
    public suspend fun share(file: MailFile): MailResult          // the system share sheet (S524)
    public suspend fun clear()                                    // removes the file left for a mail app
}
```

- **Android.** The attachment is written to `reports/` in the app's cache folder and offered through the app's own
  `ContentProvider` (platform API, no new dependency; `FileProvider` would need `androidx.core`). The provider is not
  exported, grants read access per intent only, serves files of `reports/` alone (a canonical path outside it, or any
  other name, is refused), opens read-only, and answers a query with the display name and size only. The draft is
  `ACTION_SEND` with a `mailto:` selector, so only mail apps answer; with none, starting it throws
  `ActivityNotFoundException`, which is the "no mail app" answer (minSdk 30 would need a `<queries>` entry to ask
  first). "Share report" is a plain `ACTION_SEND` chooser.
- **iOS.** The system mail composer (`MessageUI`, part of the SDK) with the file attached, when the device can send
  mail; otherwise "no mail app", and "Share report" opens the share sheet with the file. Each answers once it is
  closed: `Sent` for a draft sent or saved, or a file the sheet sent somewhere, else `Cancelled`. A screen UIKit does
  not show is "no mail app". Compiled only.
- **Desktop** (owner, 2026-12-22). The report file goes through the normal save dialog first; then the email opens
  (`java.awt.Desktop.mail`). The body's last line, the same on every platform, asks for the file by its name, never its
  folder's path, which can hold the user's name: "The report is in the file flaremap-report.txt. If it is not attached,
  please attach it." So the preview shows exactly what is sent. Closing the dialog opens no email. The file is written
  beside the chosen place and moved there when complete (the export's `fileTarget`), so a file the user chose to
  replace stays if the writing fails. Without a mail handler the answer is "no mail app", after the file is saved. The export's `ExportSaves` is not used: its toasts, "Try again" and unlock are the export's.
- One report file is kept on the phones, in the app's cache or temporary folder: the next report replaces it and "Delete
  log" removes it (`clear()`); the system may also clear that folder. It is not removed at start, because a draft left
  open in a mail app may still read it. The desktop keeps none: the file is where the user saved it.

**5. The crash offer** (integrator's choices, S1060 to S1062). The record (one, masked) is offered at the next start
once the setting is known and on, in a dialog over Today, once per run. "Dismiss" deletes it; Close keeps it for the
next start; "View report" opens Logs and reports with its preview, through `LogsRoute(openReport = true)`, a flag and
never the report's text. The record is deleted once a report that holds it has gone with an email: one that opened
in a mail app (Android, desktop) or was sent or saved (iOS). A share never deletes it: Android's chooser does not say
where the file went, and the iPhone's sheet reports Copy, Save to Files and AirDrop as done too (S1062).

**6. Unchanged.** The three logger states and the masker's email and number passes stay as above. Turning the log off keeps what is written;
"Delete log" deletes it (owner, 2026-12-13, S525).

## Options rejected

- A global `Logger`: breaks constructor injection (DI-02).
- Free-text log messages from callers, with or without pattern-based scrubbing: cannot be shown to
  be complete. (Exception messages are a different input, kept and masked since 2026-11-28.)
- Crashlytics or any SDK now: decided against; it comes later in its own module.

## Consequences

- The preview screen belongs to Settings and is built with that feature; the foundation delivers the
  log, the marker, the report text and the address builder, each with tests.
- `issueUrl` needs the repository decision; until then the repository is a constructor value with no
  default and the function is covered by tests only.
- A crash inside the rolling writer's queue can lose the last lines; the marker file holds the
  stack regardless.
- When Kermit's writer fails to write or roll a file, Kermit itself prints the IO exception and the
  file path to the console (`println`, `printStackTrace`); `core:logging` cannot stop it. A reviewer
  item in `UNVERIFIED.md`.
- Unverified until a Mac build: the iOS unhandled-exception hook, the iOS link of Kermit and
  `kotlinx-io`, and the masker's character categories and email pattern on Kotlin/Native.

## Design check

- Patterns: Facade over Kermit; Adapter for each platform crash hook; State for the logging switch,
  held as one immutable value. Chain of Responsibility (writer lists) is Kermit's own and is not
  re-exposed.
- SOLID: interface segregation (small interfaces by consumer: features log, Settings reads and
  toggles, the root checks for a crash, the crash handler records one, each platform gives frames);
  dependency inversion keeps Kermit replaceable.
- Clean Architecture: the logger is a boundary so that a reporting SDK can later sit behind it
  without touching features. No domain type beyond `CrashReport` and `LogTag`.
