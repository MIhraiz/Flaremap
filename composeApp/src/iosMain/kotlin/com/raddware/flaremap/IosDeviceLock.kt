package com.raddware.flaremap

import com.raddware.flaremap.core.platform.DeviceLock
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.suspendCancellableCoroutine
import org.koin.core.annotation.Single
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAErrorPasscodeNotSet
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import kotlin.coroutines.resume

/**
 * The reason given to the check that never prompts. LocalAuthentication refuses an empty reason; this one is never
 * shown, so it holds no words to translate (UI-03).
 */
private const val NO_PROMPT_REASON = "\u2026"

/**
 * Found by the common scan. Asks through LocalAuthentication's device-owner policy: Face ID or Touch ID with the
 * passcode as the fallback, the system's own prompt, with no library (plan section 12).
 *
 * [availability] evaluates the same policy with interaction not allowed, so no prompt shows: a device without a
 * passcode answers "passcode not set", and any other answer means a prompt could ask (S773). `canEvaluatePolicy` would
 * say the same, but its error argument is a C pointer, whose opt-in KT-02 does not allow here.
 */
@Single
internal class IosDeviceLock : DeviceLock {
    override suspend fun availability(): LockAvailability = suspendCancellableCoroutine { continuation ->
        val context = LAContext()
        context.interactionNotAllowed = true
        continuation.invokeOnCancellation { context.invalidate() }
        context.evaluatePolicy(LAPolicyDeviceOwnerAuthentication, NO_PROMPT_REASON) { success, error ->
            continuation.resume(if (success) LockAvailability.Available else lockAvailabilityOf(error?.code))
        }
    }

    override suspend fun unlock(reason: String): UnlockResult = suspendCancellableCoroutine { continuation ->
        val context = LAContext()
        // Invalidating the context closes its prompt, which then replies with a cancel that is not used.
        continuation.invokeOnCancellation { context.invalidate() }
        context.evaluatePolicy(LAPolicyDeviceOwnerAuthentication, reason) { success, error ->
            continuation.resume(if (success) UnlockResult.Unlocked else unlockResultOf(error?.code))
        }
    }
}

/**
 * What the check without a prompt answered when it did not pass: no passcode set is [LockAvailability.NoCredential];
 * any other answer, "not interactive" above all, means a prompt could ask (S773).
 */
internal fun lockAvailabilityOf(errorCode: Long?): LockAvailability = when (errorCode) {
    LAErrorPasscodeNotSet -> LockAvailability.NoCredential
    else -> LockAvailability.Available
}

/**
 * What a prompt that did not unlock means: no passcode set is [UnlockResult.NoCredential]; every other end (the user's,
 * the app's or the system's cancel, a failed attempt, a lockout) unlocked nothing and is [UnlockResult.Cancelled].
 */
internal fun unlockResultOf(errorCode: Long?): UnlockResult = when (errorCode) {
    LAErrorPasscodeNotSet -> UnlockResult.NoCredential
    else -> UnlockResult.Cancelled
}
