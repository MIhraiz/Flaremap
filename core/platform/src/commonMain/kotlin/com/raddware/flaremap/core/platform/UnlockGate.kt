package com.raddware.flaremap.core.platform

/**
 * The device's own unlock before the app hands out or deletes what it holds, asked for only while App lock is on
 * (S874). Every such action asks here, so there is one rule. Implemented in `:composeApp` on [DeviceLock] and the
 * stored setting.
 */
public interface UnlockGate {
    /**
     * Waits for the user's answer. Only [UnlockResult.Unlocked] lets the action go on; with App lock off it comes at
     * once and no prompt shows. `null` means that it could not be read whether App lock is on.
     *
     * @param reason the text the platform's prompt shows, from the caller's string resources (UI-03).
     */
    public suspend fun ask(reason: String): UnlockResult?
}
