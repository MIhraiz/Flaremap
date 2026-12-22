package com.raddware.flaremap.core.platform

/**
 * The device's own unlock before the app hands out or deletes what it holds. Every such action asks here, so the rules
 * are in one place: [ask] while the data can be read, only while App lock is on (S874), and [askDevice] while it cannot
 * (ADR 0015, decision 7). Implemented in `:composeApp` on [DeviceLock] and the stored setting.
 */
public interface UnlockGate {
    /**
     * Waits for the user's answer. Only [UnlockResult.Unlocked] lets the action go on; with App lock off it comes at
     * once and no prompt shows. `null` means that it could not be read whether App lock is on.
     *
     * @param reason the text the platform's prompt shows, from the caller's string resources (UI-03).
     */
    public suspend fun ask(reason: String): UnlockResult?

    /**
     * For when the App lock setting cannot be read, which it does not try: asks whenever the device has a lock (owner,
     * 2026-12-21) and waits for the user's answer. With no lock the app can use nothing is asked and the answer is
     * [UnlockResult.Unlocked] (S1079). [UnlockResult.NoCredential] and [UnlockResult.NotAvailable] mean that the device
     * said it had a lock and the prompt then could not be shown (S1080).
     *
     * @param reason the text the platform's prompt shows, from the caller's string resources (UI-03).
     */
    public suspend fun askDevice(reason: String): UnlockResult
}
