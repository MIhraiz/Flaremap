package com.raddware.flaremap.feature.onboarding.impl

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTimeInput

/**
 * The reminder step under its title and line: the evening time in Material's boxes, centred (onboarding drafts;
 * S923). Material's boxes cannot be turned off, so a change made while the step stores is still kept in the answer.
 */
@Composable
internal fun ReminderStepContent(
    answer: ReminderAnswer,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppTimeInput(
        minuteOfDay = answer.minuteOfDay,
        onChange = { onIntent(OnboardingIntent.ReminderTimeChanged(it)) },
        modifier = modifier.padding(top = AppTheme.spacing.x6),
    )
}
