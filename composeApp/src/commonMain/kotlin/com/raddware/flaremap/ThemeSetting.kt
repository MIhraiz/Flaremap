package com.raddware.flaremap

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.text.intl.Locale
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.ThemeMode
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.Single

/** The stored text of [SettingKey.ThemeMode]: follow the system. */
internal const val THEME_SYSTEM: String = "system"

/** The stored text of [SettingKey.ThemeMode]: always light. */
internal const val THEME_LIGHT: String = "light"

/** The stored text of [SettingKey.ThemeMode]: always dark. */
internal const val THEME_DARK: String = "dark"

/**
 * The theme the user chose, read from the stored setting (ADR 0007, decision D6). A single, so it outlives an Android
 * activity: [lastMode] lets a recreated root start in the mode already shown instead of flashing [ThemeMode.System].
 */
@Single
internal class ThemeSetting(private val settings: SettingsStore) {
    private val last = MutableStateFlow(ThemeMode.System)

    /** The mode [modes] last gave in this process; [ThemeMode.System] before the first read. */
    val lastMode: ThemeMode get() = last.value

    /**
     * The stored mode, then each change. Not set, or a text that is none of the three, is [ThemeMode.System], the
     * default. A failed read gives nothing, so the theme keeps what it shows, and the store's flow then ends: changes
     * are not followed until the setting is read again, when [modes] is collected again (the root is composed again).
     */
    fun modes(): Flow<ThemeMode> = settings.observe(SettingKey.ThemeMode).mapNotNull { outcome ->
        when (outcome) {
            is Outcome.Failure -> null
            is Outcome.Success -> themeModeOf(outcome.value)
        }
    }.onEach { last.value = it }
}

/** [text] as a mode; anything but [THEME_LIGHT] and [THEME_DARK] is the default (ARCH-04). */
internal fun themeModeOf(text: String?): ThemeMode = when (text) {
    THEME_LIGHT -> ThemeMode.Light
    THEME_DARK -> ThemeMode.Dark
    else -> ThemeMode.System
}

/**
 * [AppTheme] in the mode of [setting]. The read is asynchronous, so the theme starts in [ThemeSetting.lastMode]
 * ([ThemeMode.System] at cold start) and changes when the stored mode arrives or changes; there is no first-frame hold
 * (owner, 2026-11-25; ADR 0007). After a failed read it keeps its mode and follows no change until it is composed
 * again.
 *
 * Motion is reduced as [motion]'s mode and the device's preference say (`DESIGN_SYSTEM.md` section 7), the same way:
 * it starts with the values last in use (full motion at cold start) and follows each change of either.
 *
 * [language] is the device's ([deviceLanguage]) until the language setting replaces this call (localization plan,
 * L6b); the theme sets the direction and fonts from it.
 */
@Composable
internal fun FlaremapTheme(
    setting: ThemeSetting,
    motion: MotionSetting,
    systemIsDark: Boolean = isSystemInDarkTheme(),
    language: AppLanguage = deviceLanguage(),
    content: @Composable () -> Unit,
) {
    val modes = remember(setting) { setting.modes() }
    val mode by modes.collectAsState(setting.lastMode)
    val motionModes = remember(motion) { motion.modes() }
    val motionMode by motionModes.collectAsState(motion.lastMode)
    val deviceValues = remember(motion) { motion.deviceAsksForReducedMotion() }
    val deviceAsksForReducedMotion by deviceValues.collectAsState(motion.lastDeviceValue)
    AppTheme(
        darkTheme = mode.isDark(systemIsDark),
        reducedMotion = motionMode.isReduced(deviceAsksForReducedMotion),
        language = language,
        content = content,
    )
}

/** The device's language; one the app has no text for is English (ADR 0012, section 2). */
internal fun deviceLanguage(): AppLanguage = appLanguageOf(Locale.current.language)

/** The language of the language [tag], such as "ar"; one the app has no text for is English (ADR 0012). */
internal fun appLanguageOf(tag: String): AppLanguage =
    AppLanguage.entries.firstOrNull { it.tag == tag } ?: AppLanguage.English
