# 0013: Desktop device lock: the OS's own unlock through the foreign function API

- Status: Accepted by the owner on 2026-12-18, who answered all five questions with the recommendation ("Owner
  answers", at the end; S780 to S784). Built on 2026-12-18 (S820 to S831) and corrected on 2026-12-19 (S832); no
  real prompt has been seen on any system yet (`UNVERIFIED.md`). No library is added (PROC-04).
- Date: 2026-12-18
- Rules: ARCH-02, KMP-01, KMP-02, KMP-04, TEST-01, TEST-02, UI-03, PROC-01, PROC-03, PROC-04, PROC-05, and "never
  crash" (owner, 2026-12-02).
- Implements: plan `2026-12-05-p1-features.md` 7.6 P5, the desktop part. Android (`BiometricPrompt`) and iOS
  (`LAContext`) are another lane's and are not decided here.
- Documents reworded with the acceptance (they predated S527, which ranks above them as an owner decision):
  `SPEC.md` Platforms table, row I1 ("Not available on desktop in P1") and the I1 notes; the plan's 7.6 P5
  ("desktop not available") and section 12 ("an app passcode on Linux"). The KDoc of `DeviceLock` stays: it is
  still true (a system with no lock answers `NotAvailable`).

## Context

Owner, 2026-12-13 (S527, brief 22 Q9): the app lock is on desktop in P1, using the OS unlock: Windows Hello or
Touch ID where the device has it; otherwise the OS account password through the OS's own prompt, Linux included;
the app holds no secret of its own. S528: turning the lock off asks for the device unlock after the dialog's
button, and a failed or cancelled unlock leaves the lock on. Turning it on asks too.

The contract exists: `DeviceLock` in `core:platform` (`availability()`, `unlock(reason)`), with the results
`Unlocked`, `Cancelled`, `NoCredential` and `NotAvailable`, and `FakeDeviceLock` in `core:testing`. The desktop class
goes in `:composeApp`'s `jvmMain` (KMP-02).

The desktop runs on JDK 25 (JBR) with `--enable-native-access=ALL-UNNAMED` in both launchers, and already calls
`user32`, the Objective-C runtime and GIO through `java.lang.foreign` with no library (ADR 0002;
`DesktopMotionReaders.kt`). The packages are `.msi`, `.dmg` and `.deb`, built by the Compose plugin's jpackage
tasks, each only on its own OS. No installer has been built yet and nothing desktop has been run on macOS or Linux
(`UNVERIFIED.md`). The development machine is Windows 11.

What makes this harder than reduced motion: every prompt is asynchronous or blocking and user-paced; Windows Hello is
a WinRT (COM) API; LocalAuthentication answers through an Objective-C block; and polkit only asks for the user's own
password for an action that a root-owned policy file declares.

## Decision

Option A below (owner, 2026-12-18): **the foreign function API in the app's own process on Windows and macOS,
and the `pkcheck` program on Linux. No library, no native helper, nothing to compile outside Kotlin.**

### Shape

- `DesktopDeviceLock` (`:composeApp` `jvmMain`, annotated for Koin scanning) implements `DeviceLock`. It picks one
  `DesktopUnlocker` by `os.name`, as `desktopMotionReader` does; an unknown system answers `NotAvailable`.
- `DesktopUnlocker` is an internal interface with suspend calls: availability and unlock (reason, window handle),
  run on the lock thread. Cancellation is the coroutine's own: each unlocker polls the OS's answer and, when
  cancelled, dismisses the prompt and waits for it to end (amended 2026-12-18, S820; it first said blocking calls
  plus a separate cancel). One implementation per OS. Each takes a thin native seam (an interface over the raw calls, returning raw
  codes) so the mapping to the four results is a pure function.
- Threading: every native call runs on one dedicated thread behind an injected dispatcher (TEST-02), never on the AWT
  event thread, so the window keeps painting while the prompt is open. A `Mutex` allows one prompt at a time; a
  second `unlock` waits. Results come back through the suspend function; `Dispatchers.Main` is not blocked (KMP-04).
- Coroutine cancellation dismisses the prompt where the OS allows it (per OS below) and never reports `Unlocked`.
- Never crash: every call is wrapped; each exception type that linking or calling is documented to throw (the
  foreign function API, `ProcessBuilder`, the method-handle lookup) becomes `NotAvailable` and is logged by type
  (ADR 0008); any other exception goes on to the caller, as KT-08 asks (amended 2026-12-18, S821; it first said
  any `Throwable`). An upcall's target catches the documented types itself, because an exception leaving an upcall
  ends the JVM
  ([Linker](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/foreign/Linker.html)). What
  cannot be caught is a wrong descriptor or pointer: that is a native crash. It is the cost of this option and the
  reason every descriptor is checked on a real machine before the row leaves `UNVERIFIED.md`.

### Windows

1. **Hello.** Get the activation factory of `Windows.Security.Credentials.UI.UserConsentVerifier`
   ([RoGetActivationFactory](https://learn.microsoft.com/en-us/windows/win32/api/roapi/nf-roapi-rogetactivationfactory),
   `combase.dll`), call `CheckAvailabilityAsync`, and when it answers `Available` call
   `IUserConsentVerifierInterop::RequestVerificationForWindowAsync(hwnd, message, riid, out)`, the documented path
   for a desktop app
   ([class](https://learn.microsoft.com/en-us/uwp/api/windows.security.credentials.ui.userconsentverifier),
   [interop](https://learn.microsoft.com/en-us/windows/win32/api/userconsentverifierinterop/nf-userconsentverifierinterop-iuserconsentverifierinterop-requestverificationforwindowasync)).
   The class is documented as agile with threading model "Both". The interop method's page gives Windows build
   22000 as its minimum; where the interface is not there, the flow goes to step 2.
2. **Password.** When Hello answers `DeviceNotPresent`, `NotConfiguredForUser` or `DisabledByPolicy`, show
   [CredUIPromptForWindowsCredentialsW](https://learn.microsoft.com/en-us/windows/win32/api/wincred/nf-wincred-creduipromptforwindowscredentialsw)
   (`credui.dll`) with `CREDUIWIN_ENUMERATE_CURRENT_USER`, the caption and `reason` in `CREDUI_INFO`, and the app
   window as parent (a modal dialog centred on it). Hand the returned buffer, unopened, to
   [LsaLogonUser](https://learn.microsoft.com/en-us/windows/win32/api/ntsecapi/nf-ntsecapi-lsalogonuser)
   (`secur32.dll`) with the authentication package the prompt returned. Its handle comes from
   [LsaConnectUntrusted](https://learn.microsoft.com/en-us/windows/win32/api/ntsecapi/nf-ntsecapi-lsaconnectuntrusted),
   which that page names for every call that needs no `SeTcbPrivilege`; this one needs none (no
   subauthentication package, no S4U logon, `LocalGroups` null). Compare the
   SID of the resulting token with the process token's (`EqualSid`), because the prompt lets the person pick
   another account; then zero the buffer and `CoTaskMemFree` it, as the prompt's page requires, and close
   the token. A wrong password shows the prompt again with the error code in `dwAuthError`, at most three times.
   This is the flow Chromium uses to re-authenticate on Windows
   ([`password_manager_util_win.cc`](https://chromium.googlesource.com/chromium/src/+/refs/heads/main/chrome/browser/password_manager/password_manager_util_win.cc),
   read 2026-12-18). `CredUnPackAuthenticationBuffer` plus `LogonUserW` is rejected: it puts the plain password in
   the app's memory, which the `LsaLogonUser` route avoids.
- **Can the foreign function API do it? Yes, with no upcall.** WinRT is COM: an interface pointer is a pointer to
  a table of function pointers, each callable through a downcall handle. Strings are `WindowsCreateString`. The
  asynchronous result is read by polling
  [IAsyncInfo](https://learn.microsoft.com/en-us/windows/win32/api/asyncinfo/nn-asyncinfo-iasyncinfo) `get_Status`
  (a short suspend delay between reads) and then `GetResults`, so no COM callback object is built. No call reads
  `GetLastError`: every error comes from a return value (an `HRESULT`, the prompt's code, or an `NTSTATUS` turned
  into a Win32 error by `LsaNtStatusToWinError`), and a failed `BOOL` call of the account check is read as another
  account. The buffer is zeroed through its memory segment, because `SecureZeroMemory` is an inline function of
  `winnt.h`, not an export the foreign function API can call (corrected 2026-12-19 to match the code; it first said
  `GetLastError` read with the linker's `captureCallState` option, and `SecureZeroMemory`). The interface IDs, the
  method order, `GetResults` and `RoInitialize` come from the Windows SDK headers when the class is written; their
  pages were not read for this ADR.
- The lock thread initialises the Windows Runtime once (`RoInitialize`, multithreaded).
- Window handle: `ComposeWindow.windowHandle` ("returns HWND on Windows", Compose sources) of the showing window.
- Cancellation: `IAsyncInfo::Cancel` for Hello. The credential prompt has no documented way to be closed by the
  caller; a cancelled coroutine's prompt stays until the person closes it, and its answer is dropped.
- `availability()`: Hello `Available` gives `Available`. Otherwise `Available` as well, because the password
  prompt exists on every Windows; whether the account has a password is found at unlock (owner, 2026-12-18,
  answer 5).
- Side effect to know: a wrong password typed in the prompt is a real failed logon; it is written to the security
  log and counts toward the machine's account lockout policy, hence the limit of three tries.

### macOS

- `LAContext` with the policy `deviceOwnerAuthentication`: "in macOS with Touch ID, Apple Watch, or the user's
  password"; biometry first, then the password
  ([policy](https://developer.apple.com/documentation/localauthentication/lapolicy/deviceownerauthentication)).
  `canEvaluatePolicy:error:` answers `availability()`; `evaluatePolicy:localizedReason:reply:` shows the prompt
  ([method](https://developer.apple.com/documentation/localauthentication/lacontext/evaluatepolicy(_:localizedreason:reply:))).
  Messages are sent with `objc_msgSend` exactly as `MacMotionReader` does; the framework is loaded first.
- **The reply block is a foreign-function trampoline.** A block is a struct of `isa`, `flags`, `reserved`,
  `invoke` and `descriptor`; a block that captures nothing is a global block (`isa` = `_NSConcreteGlobalBlock`,
  flag `BLOCK_IS_GLOBAL`), and `invoke` takes the block and then the block's own arguments
  ([Block ABI](https://clang.llvm.org/docs/Block-ABI-Apple.html)). The app allocates one such struct in
  `Arena.global()` with `invoke` set to an upcall stub of `(block, BOOL, NSError*)`. Because it captures nothing,
  the answer goes to the single pending request, which the one-prompt-at-a-time `Mutex` guarantees.
- The reply "is evaluated on a private queue internal to the framework", so the upcall arrives on a thread the JVM
  did not start. The Javadoc does not say this is supported. HotSpot's JDK 25 source attaches such a thread
  (`UpcallLinker::maybe_attach_and_get_thread`, `AttachCurrentThreadAsDaemon`). This is the main unverified point
  of the option; if it fails on a Mac, the fallback is option B for macOS only.
- `canEvaluatePolicy` is never called inside the reply (Apple: possible deadlock).
- Cancellation: `[context invalidate]`, which ends the pending evaluation with `appCancel`
  ([invalidate](https://developer.apple.com/documentation/localauthentication/lacontext/invalidate())).
- Constants (`LAPolicy`, `LAError` codes) come from the SDK headers when the class is written, not from memory.
- The reason text: Apple asks for a short reason that does not include the app name, which macOS shows in the
  dialog's title. In a packaged app the name is the bundle's; in a development run it is expected to be the
  `java` launcher's (unverified). The same `reason` string serves all platforms, so its wording must read well
  after the system's own lead-in on macOS; that wording belongs to the screen's lane.

### Linux

- polkit, asked through [`pkcheck`](https://www.freedesktop.org/software/polkit/docs/latest/pkcheck.1.html):
  `pkcheck --action-id com.raddware.flaremap.unlock --process <pid>,<start-time>,<uid> --allow-user-interaction`,
  run as a child process. The three-part `--process` form is the one the manual requires ("New code should always
  use pid,pid-start-time,uid"). The session's own polkit agent draws the prompt; the app never sees the password.
- An unprivileged process may ask about itself. polkit's backend allows a check "for another process owned by the
  *same* user but not if details are passed (otherwise you'd be able to spoof the dialog)"
  ([source](https://github.com/polkit-org/polkit/blob/main/src/polkitbackend/polkitbackendinteractiveauthority.c),
  read 2026-12-18; the manual pages do not say it). So no `--detail` is passed.
- **A policy file is needed.** The action is declared in
  `/usr/share/polkit-1/actions/com.raddware.flaremap.policy` with `allow_any`, `allow_inactive` and `allow_active`
  all `auth_self`: "authentication by the owner of the session"
  ([polkit(8)](https://www.freedesktop.org/software/polkit/docs/latest/polkit.8.html)). Never `auth_self_keep`,
  which would let a second unlock pass for some minutes without a prompt. The manual's warning that `auth_self` is
  "not restrictive enough for most uses on multi-user systems" is about granting privilege; this action grants none.
- **Installing it.** The file must be in the `.deb`. The Compose plugin passes jpackage its own `--resource-dir`
  (read in `AbstractJPackageTask.kt`) and documents no way to add a package script or a file outside the app's
  folder ([native distributions](https://kotlinlang.org/docs/multiplatform/compose-native-distribution.html)). So a
  `build-logic` task repacks the built `.deb` (`dpkg-deb -R`, add the file, `dpkg-deb -b`) on the Linux build host,
  where `dpkg-deb` is a base tool. Unverified until the first Linux package build.
- `pkexec` is rejected: its default action asks for an administrator
  ([pkexec(1)](https://www.freedesktop.org/software/polkit/docs/latest/pkexec.1.html)), it runs a program as
  another user, which nothing here needs, and Debian ships it apart from `polkitd`, the package that holds
  `pkcheck` and `pkaction` ([file list](https://packages.debian.org/trixie/amd64/polkitd/filelist)).
- The prompt cannot show `reason` (details are refused, above): its text is the action's `message` element in the
  policy file, translated with
  `xml:lang`. That is one English and one Arabic sentence in XML, outside ADR 0012's string classes; it is a named
  exception (owner, 2026-12-18, answer 3): "Authentication is needed to unlock Flaremap".
- `availability()`: `pkcheck` and `pkaction` are found in `/usr/bin`, or else `/bin`, and `pkaction --action-id`
  knows the action, else `NotAvailable`. They are never looked up on `PATH`, where a folder the user can write may
  come first and a program there that exits with 0 would unlock with no prompt (amended 2026-12-19, S832). So a
  development run, or any install that is not the `.deb`, has no lock and the Privacy row degrades (ARCH-02). An
  account with no password cannot be told apart beforehand; `NoCredential` is never reported on Linux (unverified what the agent does for such an account).
- Cancellation: the child process is destroyed. That the agent's dialog then closes is unverified.

### Failure mapping

There is no "failed" result. A failed unlock and a cancelled one are handled alike (S528), so both are
`Cancelled`, on all platforms (owner, 2026-12-18, answer 4).

| Result | Windows | macOS | Linux |
|---|---|---|---|
| `Unlocked` | Hello `Verified`; or `LsaLogonUser` succeeds and the SID is the process's | reply `success` | `pkcheck` exit 0 |
| `Cancelled` | Hello `Canceled`, `RetriesExhausted`, `DeviceBusy`; prompt `ERROR_CANCELLED`; three wrong passwords; another account's credentials | `userCancel`, `systemCancel`, `appCancel`, `authenticationFailed`, `userFallback` | exit 3 (dismissed); exit 1 (not authorized) when the action is installed |
| `NoCredential` | the logon fails with `ERROR_ACCOUNT_RESTRICTION` (a blank password, per Chromium's `LogonUser` check; unverified through `LsaLogonUser`) | `passcodeNotSet`, from `canEvaluatePolicy` or the reply | never |
| `NotAvailable` | the prompt fails to load; any other `HRESULT` or error; a documented exception | `notInteractive`; any other error; a documented exception | exit 2 (no agent), 126, 127; action or `pkcheck` missing; a documented exception |

Hello's `DeviceNotPresent`, `NotConfiguredForUser` and `DisabledByPolicy` are not results: they send the flow to
the password prompt. Enum values:
[result](https://learn.microsoft.com/en-us/uwp/api/windows.security.credentials.ui.userconsentverificationresult),
[availability](https://learn.microsoft.com/en-us/uwp/api/windows.security.credentials.ui.userconsentverifieravailability).

### Packaging and signing

- Windows: nothing added to the `.msi`; only system DLLs are called. No signing change.
- macOS: nothing added to the bundle and no new executable to sign. No LocalAuthentication entitlement or
  `Info.plist` key was found in the pages read; whether a signed, notarised, hardened-runtime build needs one is
  unverified (the app is not signed yet).
- Linux: the policy file in the `.deb` (above). No dependency on `polkitd` is added for now (S831); it would take
  the same repacking route. Without polkit the lock is `NotAvailable`, not broken.
- The native-access flag is already in both launchers (ADR 0002). No new module in the runtime image is expected.
- The release build runs ProGuard (ADR 0002). The macOS upcall target is the first method in the app reached only
  by name, through a method-handle lookup; if shrinking removes it, the lookup fails and the release Mac app alone
  reports `NotAvailable`, silently. It gets a keep rule in the desktop ProGuard configuration, and the release
  distributable is its own unverified row.

### Tests (TEST-01) and `UNVERIFIED.md`

- `jvmTest`, with fakes of the native seams and no mocking library: the mapping table above, row by row, per OS;
  the Windows flow (Hello first, then password, three tries, the SID mismatch, the buffer wiped on every path);
  the Linux command line and exit codes; one prompt at a time; a cancelled coroutine never yields `Unlocked`; a
  seam that throws yields `NotAvailable`; unknown `os.name` yields `NotAvailable`. Coroutines use `runTest` and
  the injected dispatcher (TEST-02).
- No automated test shows a real prompt. Rows for `UNVERIFIED.md` when it is built:
  1. Windows, owner's machine: Hello with PIN, fingerprint or face; the password prompt on an account without
     Hello; a Microsoft account; a blank-password account; the prompt staying above the app window; cancel; the
     call from a non-UI multithreaded thread; Windows 10 (the interop's documented minimum is build 22000).
  2. macOS, needs a Mac: everything. Touch ID, password, Apple Watch; the hand-built block; the upcall on the
     framework's queue; the dialog's app name in a packaged and a development run; the signed, notarised build;
     the release (ProGuard) build keeping the upcall target; whether macOS ever answers `passcodeNotSet` (Apple's
     text ties it to iOS).
  3. Linux, needs a Linux desktop: everything. `pkcheck` asked by the app about its own process prompts for the
     user's own password; the repacked `.deb` installs the policy; GNOME's and KDE's agents
     show the Arabic and English message; fingerprint through the agent; no agent (exit 2); the child destroyed
     on cancel; an account with no password.
  4. All: the window stays responsive while a prompt is open; a second request waits for the first.

## Options

| | A. Foreign function API (chosen) | B. Native helper per OS | C. JNA |
|---|---|---|---|
| What | Kotlin only; `pkcheck` on Linux | A small `.exe` (C++ or C#) and a Swift command-line tool, run as child processes that exit with a code; `pkcheck` on Linux | `net.java.dev.jna:jna` 5.19.1 and `jna-platform` 5.19.1 (LGPL-2.1-or-later or Apache-2.0, the user's choice; ships in the app; `jna` jar 1.9 MB) |
| Dependency | none | none in the catalog; two toolchains (MSVC or .NET, Xcode) and two more build steps | two artifacts, each needing approval (PROC-04) |
| Build | compiles on any machine | each helper builds only on its OS; bundled through `appResourcesRootDir`; a second way to build native code | as today |
| Signing | none added | a second executable in the `.app` to sign and notarise, and an unsigned `.exe` in the `.msi` | its bundled native library inside the jar; effect on notarisation not checked |
| A native fault | ends the app | ends the helper only; the app reports `NotAvailable` | ends the app |
| Hard parts | COM by hand; a hand-built block | written in each platform's own language, the easy way | the same two: it has no WinRT projection and no block support, so the same hand work on another API |
| Dialog | names the app | may name the helper (unverified) | names the app |

- **A is chosen** because it adds nothing to approve, build, bundle or sign, it is the pattern ADR 0002 already
  chose, and its Windows half can be proven on the owner's machine. Its cost is hand-written COM and block code
  whose faults cannot be caught, and a macOS half nobody can run yet.
- **B** is the honest alternative: crash-isolated and simpler per platform, at the price of native toolchains and
  signing work the project does not have. It is kept as the fallback for macOS alone if A's block or its upcall
  thread fails on a real Mac.
- **C** is rejected: a shipped dependency that removes neither hard part and duplicates what the JDK now does.

Also rejected, each by one constraint: PAM through foreign functions (the app would draw the password field,
against "the OS's own prompt only"); an app passcode on Linux, as the plan's section 12 said (against "the app
holds no secret"); locking the whole session and waiting for the OS unlock (`LockWorkStation`, `loginctl`), which
hides every other window to open one app; macOS Authorization Services (not checked whether its dialog offers
Touch ID for a self-authentication right; LocalAuthentication is the API Apple documents for this).

## Consequences

- The desktop lock is a gate on the app's window, as on the phone. The database file stays readable to anyone who
  already has the OS account; encrypting it is not part of S527.
- On Linux the lock exists only in the installed `.deb`, with a fixed prompt sentence.
- On Windows without Hello the person types the account password into Windows' prompt; the app passes the sealed
  buffer to Windows and wipes it. It never reads or stores the password.
- Not decided here, for the `lock` feature's lane: what the lock screen does when the lock is on and `unlock`
  later answers `NoCredential` or `NotAvailable` (the screen lock was removed, the policy file is gone). The same
  question exists on Android and iOS.

## Tests of build-logic

The `.deb` repack's pure logic (its `dpkg-deb` command lines, the `md5sums` line and the checksum) is tested in
`build-logic/src/test`, a named TEST-01 exception (owner, 2026-12-18): `build-logic` is plain JVM build code that
no platform test source set can reach. The exception covers `build-logic`'s own tests only. They run with
`gradlew -p build-logic test`; the root build's tasks do not run them.

## Design check

- Patterns: Strategy, as a `when` over `os.name` choosing one `DesktopUnlocker` (the idiom `desktopMotionReader`
  already uses); Adapter, each unlocker turning one OS API into the four results. No factory class or registry:
  three fixed cases.
- SOLID: dependency inversion is the point under pressure; features see only `DeviceLock`, and each unlocker sees
  only its native seam, so the mapping is testable without the OS. Single responsibility: seam (raw calls),
  unlocker (flow and mapping), `DesktopDeviceLock` (thread, one-at-a-time, cancellation).
- Clean Architecture: the boundary that earns its cost already exists (`DeviceLock` in `core:platform`). No use
  case and no domain type are added: there is no business rule here, only a capability; the lock's rules live in
  the `lock` feature.

## Owner questions

Answered on 2026-12-18; see "Owner answers" below.

1. **How is the desktop unlock built?**
   - (a) Recommended: the foreign function API, as ADR 0002 does for reduced motion. No library and no helper; if
     the macOS half fails on a real Mac, a small Swift helper for macOS only comes back for approval.
   - (b) A small native helper program per OS (Windows and macOS), built and bundled with the app.
   - (c) JNA: `net.java.dev.jna:jna` 5.19.1 and `net.java.dev.jna:jna-platform` 5.19.1, LGPL-2.1-or-later or
     Apache-2.0, shipped in the desktop app.
2. **Windows without Hello: the Windows password prompt gives the app a sealed credential, which the app hands
   straight back to Windows to check and then wipes. Is that within "the app holds no secret"?**
   - (a) Recommended: yes. Nothing is stored and the app never opens it (Chromium does the same).
   - (b) No: on Windows without Hello the lock reports "no screen lock" and asks the person to set up a Hello PIN.
3. **Linux: the prompt's sentence is fixed in the installed policy file (English and Arabic) and cannot carry the
   app's own reason text. Accept that?**
   - (a) Recommended: yes, one fixed sentence, "Authentication is needed to unlock Flaremap", with its Arabic
     translation, as a named exception to ADR 0012.
   - (b) Yes, with a sentence you write.
   - (c) No: Linux has no lock in P1.
4. **A failed unlock (too many wrong tries, the reader busy, the system closing the prompt) has no result of its
   own. What does the app report?**
   - (a) Recommended: the same as cancel, on all platforms. S528 already treats them alike.
   - (b) A new `Failed` result in `DeviceLock`, which Android, iOS and the screens must then handle.
5. **Windows account with no password and no Hello: when does the person find out?**
   - (a) Recommended: when they try to turn the lock on; the "no screen lock" toast shows. The App lock row
     shows its switch, not the note, because Windows cannot be asked beforehand without a logon attempt.
   - (b) Beforehand, so the row shows the note: the app tries one blank-password logon per app start (Chromium's
     method). On an account that has a password this writes one failed logon to the Windows security log each
     start and counts once toward the lockout policy.

   Either way Linux never shows the note: polkit cannot say beforehand that an account has no password.

## Owner answers (2026-12-18)

The owner took the recommendation on each question, relayed by the coordinating session:

1. (a) The foreign function API. A Swift helper for macOS alone comes back for approval if the macOS half fails
   on a real Mac (S780).
2. (a) The sealed credential on Windows is within "the app holds no secret" (S781).
3. (a) The fixed sentence "Authentication is needed to unlock Flaremap", with its Arabic translation, as a named
   exception to ADR 0012 (S782). The Arabic text is still to be written and reviewed.
4. (a) A failed unlock is reported the same as cancel, on all platforms (S783).
5. (a) On Windows with no password and no Hello, the person finds out when turning the lock on, through the
   toast (S784).
