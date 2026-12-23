package com.raddware.flaremap.feature.settings.impl.choice

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore

/**
 * One change the user asks for on a Settings screen: the setting and the value. It is the unit of a save, of its
 * failure toast ("Motion did not change to Reduced") and of its "Try again" (owner, 2026-12-13, S520). A data class
 * per setting, so equal changes are equal.
 */
internal sealed interface SettingChange {
    /** The stored setting this change writes. */
    val key: SettingKey

    /** The text stored for this change. */
    val storedText: String

    data class Theme(val choice: ThemeChoice) : SettingChange {
        override val key: SettingKey = SettingKey.ThemeMode
        override val storedText: String = choice.storedText
    }

    data class DisplaySize(val choice: DisplaySizeChoice) : SettingChange {
        override val key: SettingKey = SettingKey.DisplaySize
        override val storedText: String = choice.storedText
    }

    data class Motion(val choice: MotionChoice) : SettingChange {
        override val key: SettingKey = SettingKey.MotionMode
        override val storedText: String = choice.storedText
    }

    data class Language(val choice: LanguageChoice) : SettingChange {
        override val key: SettingKey = SettingKey.Language
        override val storedText: String = choice.storedText
    }

    data class Haptics(val on: Boolean) : SettingChange {
        override val key: SettingKey = SettingKey.Haptics
        override val storedText: String = if (on) HAPTICS_ON else HAPTICS_OFF
    }

    /** "Keep a local log". The app's start reads the same texts (`LoggingSwitch`). */
    data class Logging(val on: Boolean) : SettingChange {
        override val key: SettingKey = SettingKey.LoggingEnabled
        override val storedText: String = if (on) LOGGING_ON else LOGGING_OFF
    }
}

/** Whether [other] is a change of the same setting, whatever its value. */
internal fun SettingChange.isSameSettingAs(other: SettingChange): Boolean = key == other.key

/** Stores this [change]; the write finishes even if the caller is cancelled (the store's contract). */
internal suspend fun SettingsStore.save(change: SettingChange): Outcome<Unit> = put(change.key, change.storedText)
