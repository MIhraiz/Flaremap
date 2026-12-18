package com.raddware.flaremap.feature.settings.impl.privacy

/*
 * The stored texts of Privacy and lock (S775). The `lock` feature and `:composeApp`'s masking observer read the same
 * texts with their own constants; a test there holds them together, because a feature cannot see another. Anything
 * that is none of the texts is the default (ARCH-04).
 */

/** How long after the app leaves the screen it locks (SPEC I1; owner, 2026-11-30, 16-b4), with its stored text. */
internal enum class LockTimeout(val storedText: String) {
    AtOnce("0"),
    OneMinute("1"),
    FiveMinutes("5"),
    FifteenMinutes("15"),
}

/** The stored [text] as a timeout; not set, or none of the texts, is the default, 1 minute (16-b4). */
internal fun lockTimeoutOf(text: String?): LockTimeout =
    LockTimeout.entries.firstOrNull { it.storedText == text } ?: LockTimeout.OneMinute

/** The stored text of a switch of this screen that is on: the lock and the masking. */
internal const val PRIVACY_ON: String = "on"

/** The stored text of a switch of this screen that is off. */
internal const val PRIVACY_OFF: String = "off"

/** Whether the stored [text] says the switch is on; not set, or any other text, is off (S9, S775). */
internal fun privacyOn(text: String?): Boolean = text == PRIVACY_ON
