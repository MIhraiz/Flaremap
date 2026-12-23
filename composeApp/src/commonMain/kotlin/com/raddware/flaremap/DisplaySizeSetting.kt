package com.raddware.flaremap

import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.whenOpen
import com.raddware.flaremap.core.designsystem.AppDensity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.Single

/** The stored text of [SettingKey.DisplaySize]: the density follows the platform. */
internal const val DISPLAY_SIZE_AUTOMATIC: String = "automatic"

/** The stored text of [SettingKey.DisplaySize]: always compact. */
internal const val DISPLAY_SIZE_COMPACT: String = "compact"

/** The stored text of [SettingKey.DisplaySize]: always default. */
internal const val DISPLAY_SIZE_DEFAULT: String = "default"

/** What [BuildInfo.platform] says on the desktop; a test holds it to `DesktopBuildInfo`. */
internal const val DESKTOP_PLATFORM: String = "Desktop"

/**
 * The Display size the user chose in Settings (SPEC, desktop density review b1). [Automatic], the default, is Compact
 * on the desktop and Default on Android and iOS, until the input type (pointer or touch) can be told (owner,
 * 2026-12-13; `docs/UNVERIFIED.md`). It sets sizes only, never layout.
 */
internal enum class DisplaySizeMode {
    Automatic,
    Compact,
    Default,
    ;

    /** The density this mode gives on the desktop ([isDesktop]) or on another platform. */
    fun density(isDesktop: Boolean): AppDensity = when (this) {
        Automatic -> if (isDesktop) AppDensity.Compact else AppDensity.Default
        Compact -> AppDensity.Compact
        Default -> AppDensity.Default
    }
}

/** [text] as a mode; anything but [DISPLAY_SIZE_COMPACT] and [DISPLAY_SIZE_DEFAULT] is the default (ARCH-04). */
internal fun displaySizeModeOf(text: String?): DisplaySizeMode = when (text) {
    DISPLAY_SIZE_COMPACT -> DisplaySizeMode.Compact
    DISPLAY_SIZE_DEFAULT -> DisplaySizeMode.Default
    else -> DisplaySizeMode.Automatic
}

/**
 * The display size the user chose, read from the stored setting like [ThemeSetting]. A single, so it outlives an
 * Android activity: [lastMode] lets a recreated root start in the density already shown.
 */
@Single
internal class DisplaySizeSetting(
    private val settings: SettingsStore,
    private val opening: DataOpening,
    buildInfo: BuildInfo,
) {
    private val isDesktop = buildInfo.platform == DESKTOP_PLATFORM
    private val last = MutableStateFlow(DisplaySizeMode.Automatic)

    /** The mode [modes] last gave in this process; [DisplaySizeMode.Automatic] before the first read. */
    val lastMode: DisplaySizeMode get() = last.value

    /** The density of [lastMode] on this platform. */
    val lastDensity: AppDensity get() = last.value.density(isDesktop)

    /** The density of [mode] on this platform. */
    fun densityOf(mode: DisplaySizeMode): AppDensity = mode.density(isDesktop)

    /**
     * The stored mode once the data is open, then each change. Not set, or a text that is none of the three, is
     * [DisplaySizeMode.Automatic]. A failed read gives nothing, so the density keeps what it shows, and changes are not
     * followed until [modes] is collected again, as for the theme.
     */
    fun modes(): Flow<DisplaySizeMode> = opening.whenOpen { settings.observe(SettingKey.DisplaySize) }
        .mapNotNull { outcome ->
            when (outcome) {
                is Outcome.Failure -> null
                is Outcome.Success -> displaySizeModeOf(outcome.value)
            }
        }
        .onEach { last.value = it }
}
