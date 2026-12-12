package com.raddware.flaremap

import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/** The device's language as the test sets it, read again on each call. */
internal class FakeDeviceLanguage(var current: String) : DeviceLanguage {
    override fun tag(): String = current
}

/** The stored text of [SettingKey.Language] that chooses [language]. */
internal fun storedTextOf(language: AppLanguage): String =
    language.pick(english = LANGUAGE_ENGLISH, arabic = LANGUAGE_ARABIC)
