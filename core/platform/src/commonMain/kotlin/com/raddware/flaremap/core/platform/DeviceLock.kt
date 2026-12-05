package com.raddware.flaremap.core.platform

/**
 * The device's own lock: biometrics or the device credential (SPEC I1). Implemented per platform in `:composeApp`
 * (KMP-02); where there is none, [availability] is [LockAvailability.NotAvailable] and [unlock] answers
 * [UnlockResult.NotAvailable] (ARCH-02). Which prompt the platform shows is plan question Q19; this shape does not
 * depend on it.
 */
public interface DeviceLock {
    /** Whether the user can unlock with the device right now; it changes when a credential is set or removed. */
    public suspend fun availability(): LockAvailability

    /**
     * Asks the user to unlock with the device and waits for the answer.
     *
     * @param reason the text the platform's prompt shows, from the caller's string resources (UI-03).
     */
    public suspend fun unlock(reason: String): UnlockResult
}

public sealed interface LockAvailability {
    /** The device can ask for biometrics or its credential. */
    public data object Available : LockAvailability

    /** The device could, but no biometric or credential is set up on it. */
    public data object NoCredential : LockAvailability

    /** The platform has no device lock the app can use (ARCH-02). */
    public data object NotAvailable : LockAvailability
}

public sealed interface UnlockResult {
    public data object Unlocked : UnlockResult

    /** The user closed the prompt. */
    public data object Cancelled : UnlockResult

    /** No biometric or credential is set up on the device. */
    public data object NoCredential : UnlockResult

    /** The platform has no device lock the app can use (ARCH-02). */
    public data object NotAvailable : UnlockResult
}
