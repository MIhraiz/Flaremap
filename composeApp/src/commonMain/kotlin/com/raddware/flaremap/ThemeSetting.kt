package com.raddware.flaremap

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.whenOpen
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
internal class ThemeSetting(private val settings: SettingsStore, private val opening: DataOpening) {
    private val last = MutableStateFlow(ThemeMode.System)

    /** The mode [modes] last gave in this process; [ThemeMode.System] before the first read. */
    val lastMode: ThemeMode get() = last.value

    /**
     * The stored mode once the data is open, then each change. Not set, or a text that is none of the three, is
     * [ThemeMode.System], the default. A failed read gives nothing, so the theme keeps what it shows, and the store's
     * flow then ends: changes are not followed until the setting is read again, when [modes] is collected again (the
     * root is composed again).
     */
    fun modes(): Flow<ThemeMode> = opening.whenOpen { settings.observe(SettingKey.ThemeMode) }.mapNotNull { outcome ->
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
 * [AppTheme] in the mode of the theme setting in [settings]. It starts in [ThemeSetting.lastMode], which
 * [StartupSettings] has read before the app's first frame (owner, 2026-12-12, replacing the accepted flash of
 * 2026-11-25; ADR 0007), and changes when the stored mode changes. After a failed read it keeps its mode and follows
 * no change until it is composed again.
 *
 * The density is the Display size's, followed the same way; Automatic is the platform's (owner, 2026-12-13).
 *
 * Motion is reduced as the motion setting's mode and the device's preference say (`DESIGN_SYSTEM.md` section 7), the
 * same way: it starts with the stored mode read at start-up and the device's last value, and follows each change of
 * either.
 *
 * [language] is the app language from [LanguageSetting], which [LocalAppProvider] passes (ADR 0012); the theme sets
 * the direction and fonts from it.
 */
@Composable
internal fun FlaremapTheme(
    settings: AppearanceSettings,
    language: AppLanguage,
    systemIsDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val setting = settings.theme
    val motion = settings.motion
    val sizes = remember(settings.displaySize) { settings.displaySize.modes() }
    val sizeMode by sizes.collectAsState(settings.displaySize.lastMode)
    val modes = remember(setting) { setting.modes() }
    val mode by modes.collectAsState(setting.lastMode)
    val motionModes = remember(motion) { motion.modes() }
    val motionMode by motionModes.collectAsState(motion.lastMode)
    val deviceValues = remember(motion) { motion.deviceAsksForReducedMotion() }
    val deviceAsksForReducedMotion by deviceValues.collectAsState(motion.lastDeviceValue)
    AppTheme(
        darkTheme = mode.isDark(systemIsDark),
        reducedMotion = motionMode.isReduced(deviceAsksForReducedMotion),
        density = settings.displaySize.densityOf(sizeMode),
        language = language,
        content = content,
    )
}
