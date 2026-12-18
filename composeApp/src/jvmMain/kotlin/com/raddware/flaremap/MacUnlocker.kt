package com.raddware.flaremap

import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * `LAError` codes (`LAError.h` and `LAPublicDefines.h` of the macOS SDK; `NS_ENUM(NSInteger, ...)`, so 64 bits).
 */
internal object MacLockError {
    const val AUTHENTICATION_FAILED = -1L
    const val USER_CANCEL = -2L
    const val USER_FALLBACK = -3L
    const val SYSTEM_CANCEL = -4L
    const val PASSCODE_NOT_SET = -5L
    const val APP_CANCEL = -9L
    const val NOT_INTERACTIVE = -1004L
}

/** What `canEvaluatePolicy:error:` answered: yes, or no with the error's code (null with no error). */
internal sealed interface MacCheck {
    data object Can : MacCheck

    data class Cannot(val code: Long?) : MacCheck
}

/** The reply block's arguments: `success`, and the error's code when there is one. */
internal data class MacReply(val success: Boolean, val code: Long?)

/** One started evaluation, holding its `LAContext`. */
internal interface MacEvaluation {
    /** `[context invalidate]`: ends a pending evaluation, which then replies `appCancel`. */
    fun invalidate()

    /** Releases the context. */
    fun release()
}

/** The raw LocalAuthentication calls of [MacUnlocker] (ADR 0013, "macOS"), with `deviceOwnerAuthentication`. */
internal interface MacLockSeam {
    /** `canEvaluatePolicy:error:` on a new context. */
    fun canEvaluate(): MacCheck

    /**
     * `evaluatePolicy:localizedReason:reply:` with [reason] on a new context. [reply] is called once, on a thread of
     * the framework's, with the reply block's arguments.
     */
    fun evaluate(reason: String, reply: (MacReply) -> Unit): MacEvaluation
}

/**
 * macOS (ADR 0013): `LAContext` with the device-owner policy, Touch ID or the Apple Watch with the account password
 * as the fallback, in the system's own dialog. A cancelled caller invalidates the context and waits for its reply
 * before releasing it, because the reply block captures nothing and answers whichever request is pending: the next
 * prompt must not start before this one has replied.
 */
internal class MacUnlocker(private val seam: MacLockSeam) : DesktopUnlocker {
    override suspend fun availability(): LockAvailability = when (val check = seam.canEvaluate()) {
        MacCheck.Can -> LockAvailability.Available
        is MacCheck.Cannot -> macLockAvailabilityOf(check.code)
    }

    override suspend fun unlock(reason: String, window: Long): UnlockResult {
        val answer = CompletableDeferred<MacReply>()
        val evaluation = seam.evaluate(reason) { reply -> answer.complete(reply) }
        try {
            return macUnlockResultOf(answer.await())
        } finally {
            withContext(NonCancellable) {
                if (!answer.isCompleted) {
                    evaluation.invalidate()
                    answer.await()
                }
                evaluation.release()
            }
        }
    }
}

/** A "no" from `canEvaluatePolicy`: no password set is no credential, anything else not available. */
internal fun macLockAvailabilityOf(code: Long?): LockAvailability = when (code) {
    MacLockError.PASSCODE_NOT_SET -> LockAvailability.NoCredential
    else -> LockAvailability.NotAvailable
}

/**
 * The reply (ADR 0013, "Failure mapping"): success unlocks; the person's, the system's or the app's cancel, a failed
 * attempt and the fallback button are cancelled (S783); no password set is no credential; "not interactive" and any
 * other error are not available.
 */
internal fun macUnlockResultOf(reply: MacReply): UnlockResult = when {
    reply.success -> UnlockResult.Unlocked
    reply.code in MAC_CANCELLED -> UnlockResult.Cancelled
    reply.code == MacLockError.PASSCODE_NOT_SET -> UnlockResult.NoCredential
    else -> UnlockResult.NotAvailable
}

private val MAC_CANCELLED = setOf(
    MacLockError.USER_CANCEL,
    MacLockError.SYSTEM_CANCEL,
    MacLockError.APP_CANCEL,
    MacLockError.AUTHENTICATION_FAILED,
    MacLockError.USER_FALLBACK,
)
