package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * Onboarding's frames (UI-07): each step, the first without Back and the trackers step as "3 of 5" after a skipped
 * metrics step, a step that is storing, loading, its own failure and the unknown failure. [language] changes nothing.
 */
internal class OnboardingPreviewProvider : ThemedPreviewParameterProvider<OnboardingState>() {
    override fun parameters(language: AppLanguage): Set<OnboardingState> {
        val content = OnboardingState(phase = ScreenPhase.Content())
        return OnboardingStep.entries.map { content.copy(step = it) }.toSet() + setOf(
            content.copy(step = OnboardingStep.Trackers, showsMetrics = false),
            content.copy(step = OnboardingStep.Illnesses, isMoving = true),
            OnboardingState(phase = ScreenPhase.Loading),
            OnboardingState(phase = ScreenPhase.Error(OnboardingFailure.DidNotLoad)),
            OnboardingState(phase = ScreenPhase.Error(ScreenError.Unexpected)),
        )
    }
}
