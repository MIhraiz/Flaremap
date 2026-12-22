package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * Onboarding's only State writer (MVI-05). Load shows the stored step, or the trackers step for a stored metrics step
 * with no metric to confirm ([OnboardingSteps.shown]). A step that did not store keeps the step and its input.
 */
internal object OnboardingReducer : Reducer<OnboardingState, OnboardingPartial> {
    override fun reduce(state: OnboardingState, partial: OnboardingPartial): OnboardingState = when (partial) {
        OnboardingPartial.Loading -> state.copy(phase = ScreenPhase.Loading)

        is OnboardingPartial.Loaded -> state.copy(
            phase = ScreenPhase.Content(),
            step = OnboardingSteps.shown(partial.step, partial.showsMetrics),
            showsMetrics = partial.showsMetrics,
            answers = partial.answers,
        )

        is OnboardingPartial.Failed -> state.copy(phase = ScreenPhase.Error(partial.error))

        OnboardingPartial.Moving -> state.copy(isMoving = true)

        // Once leaving, the busy button stays: nothing can move any more.
        OnboardingPartial.MoveFailed -> if (state.isLeaving) state else state.copy(isMoving = false)

        is OnboardingPartial.Shown ->
            state.copy(step = partial.step, showsMetrics = partial.showsMetrics, isMoving = false)

        // The busy button stays until the entry is gone.
        OnboardingPartial.Leaving -> state.copy(isLeaving = true)

        is OnboardingPartial.NameChanged -> state.withName { it.copy(name = partial.name) }

        is OnboardingPartial.RelationChosen -> state.withName { it.copy(relation = partial.relation) }
    }
}

private fun OnboardingState.withName(change: (NameAnswer) -> NameAnswer): OnboardingState =
    copy(answers = answers.copy(name = change(answers.name)))
