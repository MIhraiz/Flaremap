package com.raddware.flaremap

import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.lang.invoke.WrongMethodTypeException

/**
 * One operating system's own unlock (ADR 0013): Windows Hello or the Windows password prompt, `LAContext` on macOS,
 * polkit on Linux. Each implementation turns its native seam's raw answers into the four results. Both calls run on
 * the lock thread ([DesktopLockGate]) and may throw what the foreign function API or a child process throws; the gate
 * turns the documented types into "not available".
 */
internal interface DesktopUnlocker {
    /** Whether a prompt could ask now. Never shows a prompt. */
    suspend fun availability(): LockAvailability

    /**
     * Shows the system's prompt with [reason], over the window [window] where the system takes one (0 for none), and
     * waits for its answer. When the caller is cancelled, it closes the prompt where the system allows it and returns
     * only once the system's prompt has ended, so the next prompt never meets the answer of this one.
     */
    suspend fun unlock(reason: String, window: Long): UnlockResult
}

/**
 * Why a desktop unlock call answered "not available": the type of the exception, never its message, which can hold a
 * path under the user's home directory (SEC-01).
 */
internal enum class DesktopLockEvent : LogEvent {
    FailedIllegalArgument,
    FailedIllegalCaller,
    FailedUnsupportedOperation,
    FailedWrongMethodType,
    FailedClassCast,
    FailedIo,
    FailedSecurity,
    FailedIllegalState,
    FailedWrongThread,
    FailedNoSuchMethod,
    FailedIllegalAccess,
}

/**
 * The thread, the order and the failures of the desktop's unlock (ADR 0013, "Threading"): every call of [unlocker]
 * runs on [dispatcher], the one lock thread, never on the AWT event thread; one prompt shows at a time, and a second
 * [unlock] waits until the first prompt has ended, even when the first caller was cancelled. A cancelled caller never
 * gets [UnlockResult.Unlocked]: `withContext` gives a cancelled caller its cancellation, whatever the block answered.
 * Availability does not wait for the one-prompt order, so a screen can read it while Hello, the macOS dialog or
 * polkit's dialog shows; while the Windows password prompt, which blocks the lock thread, is open, it waits for the
 * thread like every other call.
 *
 * A call that throws one of the types the foreign function API and `ProcessBuilder` document is "not available",
 * logged by the type only (KT-08; SEC-01). Any other exception is passed on to the caller. [window] gives the handle of
 * the app's window for the prompt's parent; it is read on the lock thread. No [unlocker] (a system with none) is "not
 * available" with no call.
 */
internal class DesktopLockGate(
    private val unlocker: DesktopUnlocker?,
    private val dispatcher: CoroutineDispatcher,
    private val logger: AppLogger,
    private val window: () -> Long,
) {
    private val onePrompt = Mutex()

    suspend fun availability(): LockAvailability {
        val unlocker = unlocker ?: return LockAvailability.NotAvailable
        return withContext(dispatcher) {
            orNotAvailable(LockAvailability.NotAvailable) { unlocker.availability() }
        }
    }

    suspend fun unlock(reason: String): UnlockResult {
        val unlocker = unlocker ?: return UnlockResult.NotAvailable
        return onePrompt.withLock {
            withContext(dispatcher) {
                orNotAvailable(UnlockResult.NotAvailable) { unlocker.unlock(reason, window()) }
            }
        }
    }

    /**
     * [call], or [notAvailable] when it throws what a native call or a child process is documented to throw:
     * - `IllegalArgumentException`: a library or symbol not found, or a layout the linker or an arena rejects.
     * - `IllegalCallerException`: a restricted method while native access is denied.
     * - `UnsupportedOperationException`: no native linker on this platform; `ProcessBuilder.start` where processes
     *   cannot be started.
     * - `WrongMethodTypeException`, `ClassCastException`: `invokeWithArguments` with arguments or a result that do not
     *   fit the handle.
     * - `IOException`: a child process that cannot start, or a `/proc` file that cannot be read.
     * - `SecurityException`: refused by a security manager.
     * - `IllegalStateException`: an arena or a segment used after it is closed.
     * - `WrongThreadException`: a confined arena used from another thread.
     * - `NoSuchMethodException`, `IllegalAccessException`: `MethodHandles.Lookup.findStatic` of the macOS reply's
     *   upcall target, as in a release build whose shrinking removed it (ADR 0013, "Packaging and signing").
     */
    private suspend fun <T> orNotAvailable(notAvailable: T, call: suspend () -> T): T = try {
        call()
    } catch (cancelled: CancellationException) {
        // An `IllegalStateException` too, so it is passed on before that clause (KT-04).
        throw cancelled
    } catch (_: IllegalArgumentException) {
        failed(DesktopLockEvent.FailedIllegalArgument, notAvailable)
    } catch (_: IllegalCallerException) {
        failed(DesktopLockEvent.FailedIllegalCaller, notAvailable)
    } catch (_: UnsupportedOperationException) {
        failed(DesktopLockEvent.FailedUnsupportedOperation, notAvailable)
    } catch (_: WrongMethodTypeException) {
        failed(DesktopLockEvent.FailedWrongMethodType, notAvailable)
    } catch (_: ClassCastException) {
        failed(DesktopLockEvent.FailedClassCast, notAvailable)
    } catch (_: IOException) {
        failed(DesktopLockEvent.FailedIo, notAvailable)
    } catch (_: SecurityException) {
        failed(DesktopLockEvent.FailedSecurity, notAvailable)
    } catch (_: IllegalStateException) {
        failed(DesktopLockEvent.FailedIllegalState, notAvailable)
    } catch (_: WrongThreadException) {
        failed(DesktopLockEvent.FailedWrongThread, notAvailable)
    } catch (_: NoSuchMethodException) {
        failed(DesktopLockEvent.FailedNoSuchMethod, notAvailable)
    } catch (_: IllegalAccessException) {
        failed(DesktopLockEvent.FailedIllegalAccess, notAvailable)
    }

    private fun <T> failed(event: DesktopLockEvent, notAvailable: T): T {
        logger.warn(LogTag.App, event)
        return notAvailable
    }
}
