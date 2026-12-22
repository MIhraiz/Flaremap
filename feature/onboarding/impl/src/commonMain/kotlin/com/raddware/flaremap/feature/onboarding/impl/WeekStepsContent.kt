package com.raddware.flaremap.feature.onboarding.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.data.dataStrings
import com.raddware.flaremap.core.designsystem.AppTemplateRow
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.LocalAppLanguage

/**
 * The trackers step under its title: a row per tracker, in the definition file's order, any number ticked (onboarding
 * drafts; S914). Off while the step stores.
 */
@Composable
internal fun TrackersStepContent(
    answer: TrackersAnswer,
    enabled: Boolean,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val names = dataStrings(LocalAppLanguage.current).trackers
    Column(
        modifier.padding(top = AppTheme.spacing.x6),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
    ) {
        answer.offered.forEach { tracker ->
            key(tracker) {
                AppTemplateRow(
                    label = names.tracker(tracker),
                    checked = tracker in answer.ticked,
                    onCheckedChange = { if (enabled) onIntent(OnboardingIntent.TrackerTicked(tracker, it)) },
                )
            }
        }
    }
}

/**
 * The work or school days step under its title and line: a row per day from the region's first, any number ticked;
 * none ticked means every day is free (onboarding drafts; S902). Off while the step stores.
 */
@Composable
internal fun WorkDaysStepContent(
    answer: WorkDaysAnswer,
    enabled: Boolean,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentOnboardingStrings()
    Column(
        modifier.padding(top = AppTheme.spacing.x6),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
    ) {
        answer.order.forEach { day ->
            key(day) {
                AppTemplateRow(
                    label = strings.weekday(day),
                    checked = day in answer.chosen,
                    onCheckedChange = { if (enabled) onIntent(OnboardingIntent.DayTicked(day, it)) },
                )
            }
        }
    }
}
