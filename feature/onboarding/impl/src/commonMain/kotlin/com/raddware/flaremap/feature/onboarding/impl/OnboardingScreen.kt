package com.raddware.flaremap.feature.onboarding.impl

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.designsystem.AppBackInterceptor
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppOnboardingBack
import com.raddware.flaremap.core.designsystem.AppOnboardingFrame
import com.raddware.flaremap.core.designsystem.AppOnboardingStep
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTextButton
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.BusyPrimaryAppButton
import com.raddware.flaremap.core.designsystem.PrimaryAppButton
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.rememberInputSync
import com.raddware.flaremap.core.ui.specificErrorSlot

/**
 * Onboarding (onboarding drafts; SPEC A3; ADR 0014, decision 3): the phase through `ScreenStateLayout` (UI-06), and in
 * content the step shown in [AppOnboardingFrame]: the count "N of M", Back on every step after the first, the step's
 * title, the line under it where it has one, and its body, then "Skip" where the step has it above "Next", which is
 * "Start" on the last step. While a step stores, the main button is busy and "Skip" is off. Back, the button or the
 * system's through the step's interceptor, goes one step back (S915).
 */
@Composable
internal fun OnboardingScreen(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentOnboardingStrings()
    val retry = { onIntent(OnboardingIntent.Retry) }
    ScreenStateLayout(
        phase = state.phase,
        onRetry = retry,
        modifier = modifier.fillMaxSize(),
        slots = ScreenStateSlots(
            error = specificErrorSlot<OnboardingFailure> { failure ->
                when (failure) {
                    OnboardingFailure.DidNotLoad -> ErrorState(
                        message = strings.didNotLoad,
                        action = ErrorStateAction(strings.tryAgain, onClick = retry, icon = AppIcons.Retry),
                    )
                }
            },
        ),
    ) {
        OnboardingStepFrame(state, onIntent)
    }
}

@Composable
private fun OnboardingStepFrame(state: OnboardingState, onIntent: (OnboardingIntent) -> Unit) {
    val strings = currentOnboardingStrings()
    val step = state.step
    val position = OnboardingSteps.position(step, state.showsMetrics)
    val hasBack = OnboardingSteps.before(step, state.showsMetrics) != null
    val back = { onIntent(OnboardingIntent.Back(step)) }
    // "Next" waits for the typing pause, so the answer it stores is the one on screen (UI-12).
    val sync = rememberInputSync(onSubmit = { onIntent(OnboardingIntent.Next(step)) })
    AppBackInterceptor(enabled = hasBack, onBack = back)
    AppOnboardingFrame(
        step = AppOnboardingStep(
            currentIndex = position.index,
            stepCount = position.count,
            label = strings.count(position.index + 1, position.count),
            spokenLabel = strings.spokenCount(position.index + 1, position.count),
        ),
        back = if (hasBack) AppOnboardingBack(strings.back, back) else null,
        // "Skip" above the main button, so the main button is in the same place on every step (S921).
        buttons = {
            if (OnboardingSteps.hasSkip(step)) {
                AppTextButton(
                    text = strings.skip,
                    onClick = { onIntent(OnboardingIntent.Skip(step)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isMoving,
                )
            }
            val main = if (step == OnboardingStep.Reminder) strings.start else strings.next
            if (state.isMoving) {
                BusyPrimaryAppButton(main, Modifier.fillMaxWidth())
            } else {
                PrimaryAppButton(
                    text = main,
                    onClick = sync::submit,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = sync.isSettled && state.canGoNext,
                )
            }
        },
    ) {
        StepTitle(step)
        when (step) {
            OnboardingStep.Name -> NameStepContent(state.answers.name, sync, enabled = !state.isMoving, onIntent)

            OnboardingStep.Illnesses ->
                IllnessesStepContent(state.answers.illnesses, sync, enabled = !state.isMoving, onIntent)

            OnboardingStep.Metrics -> MetricsStepContent(state.answers.metrics, enabled = !state.isMoving, onIntent)

            OnboardingStep.Trackers -> TrackersStepContent(state.answers.trackers, enabled = !state.isMoving, onIntent)

            OnboardingStep.WorkDays -> WorkDaysStepContent(state.answers.workDays, enabled = !state.isMoving, onIntent)

            OnboardingStep.Reminder -> ReminderStepContent(state.answers.reminder, onIntent)
        }
    }
}

/** The step's title as a heading, and the line under it where the step has one. */
@Composable
private fun StepTitle(step: OnboardingStep) {
    val strings = currentOnboardingStrings()
    val (title, line) = when (step) {
        OnboardingStep.Name -> strings.nameTitle to null
        OnboardingStep.Illnesses -> strings.illnessesTitle to strings.illnessesLine
        OnboardingStep.Metrics -> strings.metricsTitle to null
        OnboardingStep.Trackers -> strings.trackersTitle to null
        OnboardingStep.WorkDays -> strings.workDaysTitle to strings.workDaysLine
        OnboardingStep.Reminder -> strings.reminderTitle to strings.reminderLine
    }
    Column {
        AppText(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = AppTheme.typography.headlineLarge,
        )
        if (line != null) {
            AppText(
                text = line,
                modifier = Modifier.padding(top = AppTheme.spacing.textGap),
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Preview
@Composable
private fun OnboardingScreenPreview(
    @PreviewParameter(OnboardingPreviewProvider::class) preview: ThemedPreviewParameter<OnboardingState>,
) {
    AppPreview(preview.config) {
        OnboardingScreen(state = preview.value, onIntent = {})
    }
}
