package com.raddware.flaremap

import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import com.raddware.flaremap.core.platform.DeviceLock
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.suspendCancellableCoroutine
import org.koin.core.annotation.Single
import kotlin.coroutines.resume

/** What unlocks the app: a strong biometric or the device's PIN, pattern or password (S771). */
internal const val UNLOCK_AUTHENTICATORS: Int = Authenticators.BIOMETRIC_STRONG or Authenticators.DEVICE_CREDENTIAL

/**
 * Found by the common scan and made when Koin starts, so it follows activities from the first one. Asks through the
 * platform's own `BiometricPrompt` (minSdk 30), which offers a strong biometric or the device credential, so no
 * library is needed (S771). The prompt is the system's, shown for the resumed activity; with none resumed, nothing
 * can ask and [unlock] answers [UnlockResult.NotAvailable].
 *
 * `BiometricManager.canAuthenticate` and `BiometricPrompt.authenticate` need `android.permission.USE_BIOMETRIC`,
 * which the app's manifest declares. Should the system still refuse it, neither throws into the feature: the
 * refusal is [LockAvailability.NotAvailable] or [UnlockResult.NotAvailable] (see [askedAvailability], [startPrompt]).
 */
@Single(createdAtStart = true)
internal class AndroidDeviceLock(private val context: Context) : DeviceLock {
    private val activity = Resumed<Activity>()

    private val following = context.followActivities(
        object : ActivityLifecycleAdapter() {
            override fun onActivityResumed(activity: Activity) {
                this@AndroidDeviceLock.activity.onResumed(activity)
            }

            override fun onActivityPaused(activity: Activity) {
                this@AndroidDeviceLock.activity.onPaused(activity)
            }
        },
    )

    override suspend fun availability(): LockAvailability {
        val manager = context.getSystemService(BiometricManager::class.java)
        if (!following || manager == null) return LockAvailability.NotAvailable
        return askedAvailability { manager.canAuthenticate(UNLOCK_AUTHENTICATORS) }
    }

    override suspend fun unlock(reason: String): UnlockResult {
        val shown = activity.current
        if (!following || shown == null) return UnlockResult.NotAvailable
        return suspendCancellableCoroutine { continuation ->
            val cancel = CancellationSignal()
            continuation.invokeOnCancellation { cancel.cancel() }
            // One terminal call each prompt: succeeded or an error. A rejected attempt keeps the prompt open.
            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    continuation.resume(UnlockResult.Unlocked)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    continuation.resume(unlockResultOf(errorCode))
                }
            }
            // A refusal ends the prompt here, on the main thread, so it resumes the caller instead of crashing.
            shown.mainExecutor.execute {
                startPrompt(end = { continuation.resume(it) }) {
                    BiometricPrompt.Builder(shown)
                        .setTitle(reason)
                        .setAllowedAuthenticators(UNLOCK_AUTHENTICATORS)
                        .build()
                        .authenticate(cancel, shown.mainExecutor, callback)
                }
            }
        }
    }
}

/**
 * What [canAuthenticate] answers, through [lockAvailabilityOf]. A [SecurityException], thrown when the app may not use
 * biometrics (`USE_BIOMETRIC`), is [LockAvailability.NotAvailable], so the screen shows its note and not an error.
 */
internal fun askedAvailability(canAuthenticate: () -> Int): LockAvailability = try {
    lockAvailabilityOf(canAuthenticate())
} catch (_: SecurityException) {
    LockAvailability.NotAvailable
}

/**
 * Builds and shows the prompt through [show]. What the platform documents it may throw ends the prompt through [end]
 * as [UnlockResult.NotAvailable], so the caller is resumed and nothing is thrown on the main thread: a
 * [SecurityException] when the app may not use biometrics (`USE_BIOMETRIC`), an [IllegalArgumentException] when the
 * system rejects the prompt's arguments. Any other throw is a programming error and is not caught (KT-08).
 */
internal fun startPrompt(end: (UnlockResult) -> Unit, show: () -> Unit) {
    try {
        show()
    } catch (_: SecurityException) {
        end(UnlockResult.NotAvailable)
    } catch (_: IllegalArgumentException) {
        end(UnlockResult.NotAvailable)
    }
}

/** What `BiometricManager.canAuthenticate` answered, for the device credential or a strong biometric. */
internal fun lockAvailabilityOf(code: Int): LockAvailability = when (code) {
    BiometricManager.BIOMETRIC_SUCCESS -> LockAvailability.Available

    // With the device credential allowed, "none enrolled" means no PIN, pattern, password or biometric is set.
    BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> LockAvailability.NoCredential

    else -> LockAvailability.NotAvailable
}

/**
 * What an error that ended the prompt means (S772): no credential set is [UnlockResult.NoCredential]; hardware that is
 * missing, turned off for apps or waiting for a security update is [UnlockResult.NotAvailable]; every other end
 * (the user or the system cancelled, a timeout, a lockout, the reader busy) unlocked nothing and is
 * [UnlockResult.Cancelled]: a failed unlock is a cancel on every platform (ADR 0013, S783).
 */
internal fun unlockResultOf(errorCode: Int): UnlockResult = when (errorCode) {
    BiometricPrompt.BIOMETRIC_ERROR_NO_DEVICE_CREDENTIAL,
    BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS,
    -> UnlockResult.NoCredential

    BiometricPrompt.BIOMETRIC_ERROR_HW_NOT_PRESENT,
    BiometricPrompt.BIOMETRIC_ERROR_NOT_ENABLED_FOR_APPS,
    BiometricPrompt.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED,
    -> UnlockResult.NotAvailable

    else -> UnlockResult.Cancelled
}
