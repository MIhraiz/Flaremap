package com.raddware.flaremap.feature.settings.impl.about

import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenPhase

/** About's frames (UI-07): with a version first (the primary state), then without one and loading. */
internal class AboutPreviewProvider : ThemedPreviewParameterProvider<AboutState>() {
    override fun parameters(language: AppLanguage): Set<AboutState> = setOf(
        AboutState(phase = ScreenPhase.Content(), version = "1.2.3"),
        AboutState(phase = ScreenPhase.Content()),
        AboutState(phase = ScreenPhase.Loading),
    )
}
