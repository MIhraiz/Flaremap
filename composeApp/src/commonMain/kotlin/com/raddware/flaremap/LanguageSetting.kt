package com.raddware.flaremap

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single

/** The stored text of [SettingKey.Language]: follow the device. */
internal const val LANGUAGE_SYSTEM: String = "system"

/** The stored text of [SettingKey.Language]: always English. */
internal const val LANGUAGE_ENGLISH: String = "en"

/** The stored text of [SettingKey.Language]: always Arabic. */
internal const val LANGUAGE_ARABIC: String = "ar"

/** The language the user chose in Settings (ADR 0012, Q2). [System], the default, follows the device. */
internal enum class LanguageChoice {
    System,
    English,
    Arabic,
    ;

    /** The app language of this choice on a device whose language is [deviceTag]. */
    fun resolve(deviceTag: String): AppLanguage = when (this) {
        System -> appLanguageOf(deviceTag)
        English -> AppLanguage.English
        Arabic -> AppLanguage.Arabic
    }
}

/** [text] as a choice; anything but [LANGUAGE_ENGLISH] and [LANGUAGE_ARABIC] is the default (ARCH-04). */
internal fun languageChoiceOf(text: String?): LanguageChoice = when (text) {
    LANGUAGE_ENGLISH -> LanguageChoice.English
    LANGUAGE_ARABIC -> LanguageChoice.Arabic
    else -> LanguageChoice.System
}

/** The language of the device language [tag], such as `ar-EG`; one the app has no text for is English (ADR 0012). */
internal fun appLanguageOf(tag: String): AppLanguage =
    AppLanguage.entries.firstOrNull { it.tag == primaryLanguageOf(tag) } ?: AppLanguage.English

/**
 * The app language (ADR 0012, section 2): the stored choice, read like [ThemeSetting], with System resolved from the
 * [device]'s language. A single, so text outside composition and the screens read the same value. It starts as System,
 * so the first frame is in the device's language, and changes when the stored choice arrives or changes, with no
 * first-frame hold and no restart. The root composes [follow]; a failed read keeps the language shown, and changes are
 * not followed until [follow] starts again, as for the theme.
 */
@Single
internal class LanguageSetting(private val settings: SettingsStore, private val device: DeviceLanguage) :
    LanguageSource {
    private val current = MutableStateFlow(LanguageChoice.System.resolve(device.tag()))

    override val language: StateFlow<AppLanguage> = current.asStateFlow()

    /** Applies the stored choice and each change of it, reading the device's language again each time. */
    suspend fun follow() {
        settings.observe(SettingKey.Language).collect { outcome ->
            if (outcome is Outcome.Success) current.value = languageChoiceOf(outcome.value).resolve(device.tag())
        }
    }
}
