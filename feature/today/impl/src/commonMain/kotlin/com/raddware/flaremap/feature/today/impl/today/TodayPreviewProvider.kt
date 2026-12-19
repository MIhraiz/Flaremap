package com.raddware.flaremap.feature.today.impl.today

import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.today.impl.todayStrings

/**
 * Today's frames (UI-07): the active person first (the primary state), then nobody in the app, loading, its own failure
 * and the unknown failure.
 */
internal class TodayPreviewProvider : ThemedPreviewParameterProvider<TodayState>() {
    override fun parameters(language: AppLanguage): Set<TodayState> = setOf(
        TodayState(
            phase = ScreenPhase.Content(),
            person = TodayPerson(todayStrings(language).sampleName, Accent.Blue, IdentityShape.Square),
        ),
        TodayState(phase = ScreenPhase.Content()),
        TodayState(phase = ScreenPhase.Loading),
        TodayState(phase = ScreenPhase.Error(TodayFailure.DidNotLoad)),
        TodayState(phase = ScreenPhase.Error(ScreenError.Unexpected)),
    )
}
