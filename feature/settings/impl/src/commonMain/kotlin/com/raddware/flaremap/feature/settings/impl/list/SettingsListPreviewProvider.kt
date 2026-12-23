package com.raddware.flaremap.feature.settings.impl.list

import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.choice.ThemeChoice

/**
 * The list's frames (UI-07): the rows with Haptics on first (the primary state), then a dark theme with Haptics off
 * and the lock on, a device without haptics, a switch kept after a failed save, loading, its own failure and the
 * unknown failure. The text is the screen's own, so [language] changes nothing here.
 */
internal class SettingsListPreviewProvider : ThemedPreviewParameterProvider<SettingsListState>() {
    override fun parameters(language: AppLanguage): Set<SettingsListState> {
        val content = SettingsListState(phase = ScreenPhase.Content(), hapticsAvailable = true, logOn = true)
        return setOf(
            content,
            content.copy(theme = ThemeChoice.Dark, haptics = false, lockOn = true, logOn = false),
            content.copy(hapticsAvailable = false),
            content.copy(
                keptHaptics = false,
            ),
            SettingsListState(phase = ScreenPhase.Loading, hapticsAvailable = true),
            SettingsListState(phase = ScreenPhase.Error(SettingsListFailure.DidNotLoad), hapticsAvailable = true),
            SettingsListState(phase = ScreenPhase.Error(ScreenError.Unexpected), hapticsAvailable = true),
        )
    }
}
