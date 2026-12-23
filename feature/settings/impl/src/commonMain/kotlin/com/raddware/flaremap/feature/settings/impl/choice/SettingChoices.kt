package com.raddware.flaremap.feature.settings.impl.choice

/*
 * The choices Settings offers, each with the text it is stored as. `:composeApp` reads the same texts with its own
 * constants (`THEME_*`, `MOTION_*`, `DISPLAY_SIZE_*`, `LANGUAGE_*`); a test there holds the two together, because a
 * feature cannot see the app module. Anything that is none of the texts is the default (ARCH-04).
 */

/** The theme choice (SPEC H4): follow the device, light or dark. */
internal enum class ThemeChoice(val storedText: String) {
    System("system"),
    Light("light"),
    Dark("dark"),
}

/** The Display size choice (SPEC, desktop density review b1). */
internal enum class DisplaySizeChoice(val storedText: String) {
    Automatic("automatic"),
    Compact("compact"),
    Default("default"),
}

/** The motion choice (SPEC H4): follow the device, reduced or full. */
internal enum class MotionChoice(val storedText: String) {
    System("system"),
    Reduced("reduced"),
    Full("full"),
}

/** The language choice (ADR 0012): follow the device, English or Arabic. */
internal enum class LanguageChoice(val storedText: String) {
    System("system"),
    English("en"),
    Arabic("ar"),
}

/** The stored [text] as a choice; not set, or none of the texts, is the default. */
internal fun themeChoiceOf(text: String?): ThemeChoice = ThemeChoice.entries.firstOrNull { it.storedText == text }
    ?: ThemeChoice.System

/** The stored [text] as a choice; not set, or none of the texts, is the default. */
internal fun displaySizeChoiceOf(text: String?): DisplaySizeChoice =
    DisplaySizeChoice.entries.firstOrNull { it.storedText == text } ?: DisplaySizeChoice.Automatic

/** The stored [text] as a choice; not set, or none of the texts, is the default. */
internal fun motionChoiceOf(text: String?): MotionChoice = MotionChoice.entries.firstOrNull { it.storedText == text }
    ?: MotionChoice.System

/** The stored [text] as a choice; not set, or none of the texts, is the default. */
internal fun languageChoiceOf(text: String?): LanguageChoice =
    LanguageChoice.entries.firstOrNull { it.storedText == text } ?: LanguageChoice.System

/** The stored text of Haptics when they are off; not set, or any other text, is on (SPEC H4: on by default). */
internal const val HAPTICS_OFF: String = "off"

/** The stored text of Haptics when they are on. */
internal const val HAPTICS_ON: String = "on"

/** Whether the stored [text] says Haptics are on. */
internal fun hapticsOn(text: String?): Boolean = text != HAPTICS_OFF

/** The stored texts of the logging setting. */
internal const val LOGGING_ON: String = "true"
internal const val LOGGING_OFF: String = "false"

/** Whether the log is on; not set is on. `null` for any other text: the choice cannot be read (`LoggingSwitch`). */
internal fun loggingOn(text: String?): Boolean? = when (text) {
    null, LOGGING_ON -> true
    LOGGING_OFF -> false
    else -> null
}
