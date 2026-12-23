package com.raddware.flaremap

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.whenOpen
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.transformWhile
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
 * [device]'s language. A single, so text outside composition and the screens read the same value. It is System, in the
 * device's language, until the stored choice is read, and changes when the choice arrives or changes, with no restart.
 * [StartupSettings] starts [follow] at application start and holds the first frame until [isRead] (owner, 2026-12-12).
 * A failed read keeps the language shown and ends [follow]; [StartupSettings] starts it again the next time the root is
 * shown, as the theme reads its setting again when it is composed again.
 *
 * Only [follow] writes the language: the stored choice and the device's language reach it as one ordered stream, so a
 * device read on the main thread and a stored change on another thread cannot overwrite each other.
 */
@Single
internal class LanguageSetting(
    private val settings: SettingsStore,
    private val opening: DataOpening,
    private val device: DeviceLanguage,
) : LanguageSource {
    private val choice = MutableStateFlow(LanguageChoice.System)
    private val readTag = MutableStateFlow(device.tag())
    private val current = MutableStateFlow(LanguageChoice.System.resolve(readTag.value))
    private val read = MutableStateFlow(false)

    override val language: StateFlow<AppLanguage> = current.asStateFlow()

    /** The device's language as last read, whatever the stored choice is. */
    val deviceTag: StateFlow<String> = readTag.asStateFlow()

    /** Whether the stored choice has been read once, or its read failed or ended; it never turns false again. */
    val isRead: StateFlow<Boolean> = read.asStateFlow()

    /**
     * Applies the stored choice, read once the data is open, and each change of it, and each device language
     * [readDevice] gives, reading the device's language again first. It returns after a failed read, or when the
     * store's flow ends.
     */
    suspend fun follow() {
        readTag.value = device.tag()
        var tag = readTag.value
        try {
            merge(storedEvents(), readTag.map(LanguageEvent::Device))
                .transformWhile { event ->
                    emit(event)
                    event is LanguageEvent.Device || (event is LanguageEvent.Stored && event.outcome is Outcome.Success)
                }
                .collect { event ->
                    when (event) {
                        is LanguageEvent.Device -> tag = event.tag

                        is LanguageEvent.Stored -> {
                            val outcome = event.outcome
                            if (outcome is Outcome.Success) choice.value = languageChoiceOf(outcome.value)
                            read.value = true
                        }

                        LanguageEvent.StoreEnded -> read.value = true
                    }
                    current.value = choice.value.resolve(tag)
                }
        } finally {
            // A read that ended without an answer, or with a failure that escaped, must not hold the first frame.
            read.value = true
        }
    }

    /**
     * Reads the device's language again; [follow] applies it if the choice is System. The root's start-up part calls it
     * after each of the root's compositions, so a device language change reaches the app when Android recreates the
     * activity for it (S303).
     */
    fun readDevice() {
        readTag.value = device.tag()
    }

    private fun storedEvents(): Flow<LanguageEvent> = opening.whenOpen { settings.observe(SettingKey.Language) }
        .map<Outcome<String?>, LanguageEvent>(LanguageEvent::Stored)
        .onCompletion { cause -> if (cause == null) emit(LanguageEvent.StoreEnded) }
}

/** What [LanguageSetting.follow] applies, in the order it arrives. */
private sealed interface LanguageEvent {
    /** A read of the stored choice. */
    data class Stored(val outcome: Outcome<String?>) : LanguageEvent

    /** The device's language, read again. */
    data class Device(val tag: String) : LanguageEvent

    /** The store's flow ended without a failure. */
    data object StoreEnded : LanguageEvent
}
