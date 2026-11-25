# 0008: Logging and the crash report

- Status: Accepted for Kermit 2.2.0 and `kermit-io` 2.2.0 behind `core:logging`, a redacted rolling
  local log that is on by default with a Settings switch, a crash leading to a previewed GitHub
  issue, no Firebase now and none on desktop. Proposed for the contract. Open: the report repository
  name (`ARCHITECTURE_REFERENCES.md`, open decision 5). Accepted on 2026-11-25: an early crash is
  recorded locally regardless of the setting (plan, D16).
- Date: 2026-11-25
- Rules: SEC-01, SEC-02, ARCH-02, ARCH-03, KT-03, KT-04, KT-05.

## Context

Checked on 2026-11-25 (Kermit documentation, published sources and module metadata):

- `kermit-io` publishes Android, JVM and iOS. `RollingFileLogWriter` takes a file name, a
  `kotlinx.io` path, a roll size and a file count. It writes through one background coroutine,
  drops messages on an IO failure and has no flush or close.
- A `Logger` can be built from a config with explicit writers; no global logger is required.
- Kermit has no generic uncaught-exception hook.
- `kermit-io` brings `kotlinx-io-core` 0.8.0 and `kotlinx-datetime` 0.7.0 into the app.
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
    public fun issueUrl(report: CrashReport): String
}
```

- `LogTag` is an enum of fixed areas (`App`, `Navigation`, `Data`, `Store`), extended when a module
  needs one. `CrashReport` is a data class: time, exception type, stack frames, app version and
  platform name. Neither can carry free text from the user.
- Kermit types appear only inside `core:logging` (SEC-01).
- Redaction is structural: there is no `String` parameter anywhere in the logging API. An event is
  an enum constant declared by the calling module (a Konsist rule requires every `LogEvent`
  implementer to be an enum), the only value is a numeric id, and a `Throwable` and each of its
  causes are written as class name and stack frames, never the message.
- Redaction tests feed marker strings through exception messages, cause messages and every other
  input, then assert they are absent from the log file, the crash marker and the issue address.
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
  when the setting is known to be off; it contains no exception message.

## Options rejected

- A global `Logger`: breaks constructor injection (DI-02).
- Free-text log messages, with or without pattern-based scrubbing: cannot be shown to be complete.
- Crashlytics or any SDK now: decided against; it comes later in its own module.

## Consequences

- The preview screen belongs to Settings and is built with that feature; the foundation delivers the
  log, the marker, the report text and the address builder, each with tests.
- `issueUrl` needs the repository decision; until then the repository is a constructor value with no
  default and the function is covered by tests only.
- A crash inside the rolling writer's queue can lose the last lines; the marker file holds the
  stack regardless.
- Unverified until a Mac build: the iOS unhandled-exception hook.

## Design check

- Patterns: Facade over Kermit; Adapter for each platform crash hook. Chain of Responsibility
  (writer lists) is Kermit's own and is not re-exposed.
- SOLID: interface segregation (four small interfaces by consumer: features log, Settings reads and
  toggles, the root checks for a crash); dependency inversion keeps Kermit replaceable.
- Clean Architecture: the logger is a boundary so that a reporting SDK can later sit behind it
  without touching features. No domain type beyond `CrashReport` and `LogTag`.
