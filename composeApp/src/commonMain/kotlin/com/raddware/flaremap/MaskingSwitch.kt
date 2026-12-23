package com.raddware.flaremap

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.whenOpen
import com.raddware.flaremap.core.platform.ScreenMasking
import org.koin.core.annotation.Single

/**
 * The stored text of [SettingKey.MaskScreens] that masks the screens; anything else, or nothing, does not (S775).
 * The settings feature writes it with its own constant, which `:composeApp` cannot see; each side's test holds its
 * literal (`MaskingSwitchTest` here, `LockTimeoutTest` in the feature).
 */
internal const val MASK_SCREENS_ON: String = "on"

/**
 * Drives [ScreenMasking] from the stored "Mask the app preview" setting, from the app's start and on each change
 * (SPEC I1; S769), so the setting holds on every screen and not only while Privacy is open. A failed read changes
 * nothing: what was applied stays, and the setting is read again [SETTING_READ_PAUSE] later, so turning masking on
 * afterwards still masks (S795, S797). Where nothing can be masked the platform's answer is `NotAvailable`, and
 * nothing else happens (ARCH-02). Nothing is read, and so nothing applied, until the data is open (ADR 0015).
 */
@Single
internal class MaskingSwitch(
    private val settings: SettingsStore,
    private val opening: DataOpening,
    private val masking: ScreenMasking,
) {
    /** Applies the setting and each change, reading it again after a failed read, until the caller is cancelled. */
    suspend fun follow(): Nothing =
        followSetting({ opening.whenOpen { settings.observe(SettingKey.MaskScreens) } }) { outcome ->
            if (outcome is Outcome.Success) masking.setMasked(outcome.value == MASK_SCREENS_ON)
        }
}
