package com.raddware.flaremap.feature.settings.impl.appearance

import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.choice.DisplaySizeChoice
import com.raddware.flaremap.feature.settings.impl.choice.LanguageChoice
import com.raddware.flaremap.feature.settings.impl.choice.MotionChoice
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.ThemeChoice

/**
 * Appearance's frames (UI-07): every group on System and Automatic first (the primary state), then Dark with Compact
 * and Reduced, Motion kept on Reduced after a failed save (F1, `f1-appearance-motion-save-failed`), the language sheet
 * (no frame was drawn for it, so these are for the owner's approval), loading, its own failure and the unknown
 * failure. The text is the screen's own, so [language] changes nothing here.
 */
internal class AppearancePreviewProvider : ThemedPreviewParameterProvider<AppearanceState>() {
    override fun parameters(language: AppLanguage): Set<AppearanceState> {
        val content = AppearanceState(phase = ScreenPhase.Content())
        val reduced = SettingChange.Motion(MotionChoice.Reduced)
        return setOf(
            content,
            content.copy(
                theme = ThemeChoice.Dark,
                language = LanguageChoice.Arabic,
                displaySize = DisplaySizeChoice.Compact,
                motion = MotionChoice.Reduced,
            ),
            content.copy(
                kept = keptOf(reduced),
            ),
            content.copy(languageSheetOpen = true),
            AppearanceState(phase = ScreenPhase.Loading),
            AppearanceState(phase = ScreenPhase.Error(AppearanceFailure.DidNotLoad)),
            AppearanceState(phase = ScreenPhase.Error(ScreenError.Unexpected)),
        )
    }
}
