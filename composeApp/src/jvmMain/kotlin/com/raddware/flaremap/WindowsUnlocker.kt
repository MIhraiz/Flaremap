package com.raddware.flaremap

import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** How often a Windows Runtime operation's status is read while it runs (ADR 0013: polled, no callback object). */
internal val WINDOWS_POLL_INTERVAL: Duration = 100.milliseconds

/** Wrong passwords before the prompt stops asking, as Chromium does (ADR 0013; the lockout policy counts each). */
internal const val WINDOWS_PASSWORD_TRIES = 3

/** `AsyncStatus` (`asyncinfo.idl`): `Started = 0, Completed, Canceled, Error`. */
internal object WindowsAsyncStatus {
    const val STARTED = 0
    const val COMPLETED = 1
}

/** `UserConsentVerifierAvailability` (`windows.security.credentials.ui.idl`). */
internal object HelloAvailability {
    const val AVAILABLE = 0
    const val DEVICE_NOT_PRESENT = 1
    const val NOT_CONFIGURED_FOR_USER = 2
    const val DISABLED_BY_POLICY = 3
    const val DEVICE_BUSY = 4
}

/** `UserConsentVerificationResult` (`windows.security.credentials.ui.idl`). */
internal object HelloResult {
    const val VERIFIED = 0
    const val DEVICE_NOT_PRESENT = 1
    const val NOT_CONFIGURED_FOR_USER = 2
    const val DISABLED_BY_POLICY = 3
    const val DEVICE_BUSY = 4
    const val RETRIES_EXHAUSTED = 5
    const val CANCELED = 6
}

/** Win32 error codes (`winerror.h`). */
internal object WindowsError {
    const val SUCCESS = 0
    const val LOGON_FAILURE = 1326
    const val ACCOUNT_RESTRICTION = 1327
    const val CANCELLED = 1223
}

/** A started Windows Runtime operation: its `IAsyncInfo` and its `IAsyncOperation<T>`, released by [close]. */
internal interface WindowsOperation {
    /** `IAsyncInfo::get_Status`. */
    fun status(): Int

    /** `IAsyncOperation<T>::GetResults` of a completed operation. */
    fun result(): WindowsAnswer

    /** `IAsyncInfo::Cancel`. */
    fun cancel()

    /** `IAsyncInfo::Close`, then both interfaces released. */
    fun close()
}

/** A raw answer of a Windows call: a value, or the failed `HRESULT`. */
internal sealed interface WindowsAnswer {
    data class Value(val value: Int) : WindowsAnswer

    data class Failed(val hresult: Int) : WindowsAnswer
}

/** How starting a Hello operation went. */
internal sealed interface WindowsStart {
    data class Started(val operation: WindowsOperation) : WindowsStart

    /**
     * The class or the interface is not on this Windows (`REGDB_E_CLASSNOTREG`, `E_NOINTERFACE`): the interop's
     * documented minimum is build 22000, so the flow goes to the password prompt (ADR 0013).
     */
    data object Missing : WindowsStart

    data class Failed(val hresult: Int) : WindowsStart
}

/** The sealed credential the password prompt returned, never opened by the app, and its authentication package. */
internal class WindowsCredential(val address: Long, val size: Int, val authenticationPackage: Int)

/** What the password prompt answered. */
internal sealed interface WindowsPrompt {
    data class Entered(val credential: WindowsCredential) : WindowsPrompt

    /** Any other return code of the prompt; `ERROR_CANCELLED` when the person closed it. */
    data class Ended(val code: Int) : WindowsPrompt
}

/**
 * What the logon of a credential answered: the Win32 error (0 when it succeeded) and, after a success, whether the
 * logged-on account is this process's own (`EqualSid` of both tokens' users).
 */
internal data class WindowsLogon(val error: Int, val sameAccount: Boolean)

/** The raw Windows calls of [WindowsUnlocker], each a thin wrapper of one documented API (ADR 0013, "Windows"). */
internal interface WindowsLockSeam {
    /** `IUserConsentVerifierStatics::CheckAvailabilityAsync`. */
    fun startHelloCheck(): WindowsStart

    /** `IUserConsentVerifierInterop::RequestVerificationForWindowAsync(window, message, ...)`. */
    fun startHelloVerification(window: Long, message: String): WindowsStart

    /** `CredUIPromptForWindowsCredentialsW` with the current user listed; blocks until the prompt closes. */
    fun prompt(window: Long, caption: String, message: String, authError: Int): WindowsPrompt

    /** `LsaLogonUser` of [credential] over `LsaConnectUntrusted`, then the two tokens' users compared. */
    fun logOn(credential: WindowsCredential): WindowsLogon

    /**
     * Zeroes [credential]'s buffer through its memory segment and frees it (`CoTaskMemFree`), as the prompt's page
     * asks; `SecureZeroMemory` is inline in `winnt.h`, not an export the foreign function API can call.
     */
    fun wipe(credential: WindowsCredential)
}

/** What Hello's check sends the flow to. */
private sealed interface HelloRoute {
    data object Verify : HelloRoute

    data object Password : HelloRoute

    data class Ended(val result: UnlockResult) : HelloRoute
}

/**
 * Windows (ADR 0013): Windows Hello when it is set up, otherwise the Windows password prompt for the signed-in
 * account. [availability] is always [LockAvailability.Available], because the password prompt exists on every Windows
 * and whether the account has a password is found at unlock (S784). [caption] is the password prompt's title.
 */
internal class WindowsUnlocker(private val seam: WindowsLockSeam, private val caption: () -> String) :
    DesktopUnlocker {
    override suspend fun availability(): LockAvailability = LockAvailability.Available

    override suspend fun unlock(reason: String, window: Long): UnlockResult = when (val route = helloRoute()) {
        HelloRoute.Verify -> when (val verified = helloVerification(window, reason)) {
            null -> password(window, reason)
            else -> verified
        }

        HelloRoute.Password -> password(window, reason)

        is HelloRoute.Ended -> route.result
    }

    private suspend fun helloRoute(): HelloRoute = when (val start = seam.startHelloCheck()) {
        WindowsStart.Missing -> HelloRoute.Password

        is WindowsStart.Failed -> HelloRoute.Ended(UnlockResult.NotAvailable)

        is WindowsStart.Started -> when (val answer = awaitAnswer(start.operation)) {
            is WindowsAnswer.Failed -> HelloRoute.Ended(UnlockResult.NotAvailable)
            is WindowsAnswer.Value -> helloRouteOf(answer.value)
        }
    }

    /**
     * Hello's answer, or null when Hello sends the flow on to the password prompt. A caller cancelled during the check
     * ends here, before Hello shows.
     */
    private suspend fun helloVerification(window: Long, reason: String): UnlockResult? {
        currentCoroutineContext().ensureActive()
        return when (val start = seam.startHelloVerification(window, reason)) {
            WindowsStart.Missing -> null

            is WindowsStart.Failed -> UnlockResult.NotAvailable

            is WindowsStart.Started -> when (val answer = awaitAnswer(start.operation)) {
                is WindowsAnswer.Failed -> UnlockResult.NotAvailable
                is WindowsAnswer.Value -> helloUnlockResultOf(answer.value)
            }
        }
    }

    /**
     * The operation's answer, its status read every [WINDOWS_POLL_INTERVAL]. A cancelled caller cancels the operation
     * and waits for it to end before it is released, so its prompt is closed before the next one shows.
     */
    private suspend fun awaitAnswer(operation: WindowsOperation): WindowsAnswer {
        try {
            var status = operation.status()
            while (status == WindowsAsyncStatus.STARTED) {
                delay(WINDOWS_POLL_INTERVAL)
                status = operation.status()
            }
            return if (status == WindowsAsyncStatus.COMPLETED) operation.result() else WindowsAnswer.Failed(status)
        } finally {
            withContext(NonCancellable) {
                if (operation.status() == WindowsAsyncStatus.STARTED) {
                    operation.cancel()
                    while (operation.status() == WindowsAsyncStatus.STARTED) delay(WINDOWS_POLL_INTERVAL)
                }
                operation.close()
            }
        }
    }

    /**
     * The password prompt, at most [WINDOWS_PASSWORD_TRIES] times, each after a wrong password showing that error.
     * Every credential is handed unopened to the logon and wiped on every path. A credential entered after the caller
     * was cancelled is wiped without a logon, which would be a real failed logon on a wrong password, and a caller
     * cancelled before a prompt ends there, before it shows.
     */
    private suspend fun password(window: Long, reason: String): UnlockResult {
        var authError = WindowsError.SUCCESS
        repeat(WINDOWS_PASSWORD_TRIES) {
            when (val attempt = passwordAttempt(window, reason, authError)) {
                is PasswordAttempt.Done -> return attempt.result
                is PasswordAttempt.Again -> authError = attempt.authError
            }
        }
        return UnlockResult.Cancelled
    }

    private suspend fun passwordAttempt(window: Long, reason: String, authError: Int): PasswordAttempt {
        currentCoroutineContext().ensureActive()
        return when (val prompt = seam.prompt(window, caption(), reason, authError)) {
            is WindowsPrompt.Ended -> PasswordAttempt.Done(promptEndedResultOf(prompt.code))

            is WindowsPrompt.Entered -> try {
                if (currentCoroutineContext().isActive) {
                    passwordAttemptOf(seam.logOn(prompt.credential))
                } else {
                    PasswordAttempt.Done(UnlockResult.Cancelled)
                }
            } finally {
                seam.wipe(prompt.credential)
            }
        }
    }
}

/** One try of the password prompt: an answer, or a wrong password that asks again showing its error. */
private sealed interface PasswordAttempt {
    data class Done(val result: UnlockResult) : PasswordAttempt

    data class Again(val authError: Int) : PasswordAttempt
}

/** Where Hello's availability sends the flow (ADR 0013, "Failure mapping"). */
private fun helloRouteOf(availability: Int): HelloRoute = when (availability) {
    HelloAvailability.AVAILABLE -> HelloRoute.Verify

    HelloAvailability.DEVICE_NOT_PRESENT,
    HelloAvailability.NOT_CONFIGURED_FOR_USER,
    HelloAvailability.DISABLED_BY_POLICY,
    -> HelloRoute.Password

    HelloAvailability.DEVICE_BUSY -> HelloRoute.Ended(UnlockResult.Cancelled)

    else -> HelloRoute.Ended(UnlockResult.NotAvailable)
}

/** Hello's verification result; null for the three that send the flow to the password prompt. */
internal fun helloUnlockResultOf(result: Int): UnlockResult? = when (result) {
    HelloResult.VERIFIED -> UnlockResult.Unlocked

    HelloResult.DEVICE_NOT_PRESENT,
    HelloResult.NOT_CONFIGURED_FOR_USER,
    HelloResult.DISABLED_BY_POLICY,
    -> null

    HelloResult.DEVICE_BUSY,
    HelloResult.RETRIES_EXHAUSTED,
    HelloResult.CANCELED,
    -> UnlockResult.Cancelled

    else -> UnlockResult.NotAvailable
}

/** The password prompt closed without a credential: the person's cancel, or a prompt that failed to show. */
private fun promptEndedResultOf(code: Int): UnlockResult =
    if (code == WindowsError.CANCELLED) UnlockResult.Cancelled else UnlockResult.NotAvailable

/** A logon's answer: unlocked only for this account; a wrong password asks again; a blank one is no credential. */
private fun passwordAttemptOf(logon: WindowsLogon): PasswordAttempt = when (logon.error) {
    WindowsError.SUCCESS -> PasswordAttempt.Done(
        if (logon.sameAccount) UnlockResult.Unlocked else UnlockResult.Cancelled,
    )

    WindowsError.LOGON_FAILURE -> PasswordAttempt.Again(logon.error)

    WindowsError.ACCOUNT_RESTRICTION -> PasswordAttempt.Done(UnlockResult.NoCredential)

    else -> PasswordAttempt.Done(UnlockResult.NotAvailable)
}
