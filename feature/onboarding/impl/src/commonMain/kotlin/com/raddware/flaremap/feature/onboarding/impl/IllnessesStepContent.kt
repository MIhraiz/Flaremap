package com.raddware.flaremap.feature.onboarding.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.designsystem.AppTemplateRow
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.ui.DebouncedTextField
import com.raddware.flaremap.core.ui.InputSync

/**
 * The illnesses step under its title and line: a row per template and "Other" last, any number ticked; a ticked
 * "Other" shows the field for its name under the rows (onboarding drafts; S907, S931). Off while the step stores.
 */
@Composable
internal fun IllnessesStepContent(
    answer: IllnessesAnswer,
    sync: InputSync,
    enabled: Boolean,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentOnboardingStrings()
    val gap = AppTheme.spacing.x2
    Column(modifier.padding(top = AppTheme.spacing.x6), verticalArrangement = Arrangement.spacedBy(gap)) {
        answer.offered.forEach { template ->
            key(template.key) {
                AppTemplateRow(
                    label = template.name,
                    checked = template.key in answer.ticked,
                    onCheckedChange = {
                        if (enabled) onIntent(OnboardingIntent.IllnessTicked(template.key, it))
                    },
                )
            }
        }
        AppTemplateRow(
            label = strings.other,
            checked = answer.otherTicked,
            onCheckedChange = { if (enabled) onIntent(OnboardingIntent.OtherTicked(it)) },
        )
        if (answer.otherTicked) {
            DebouncedTextField(
                value = answer.otherName,
                onValueChange = if (enabled) { name -> onIntent(OnboardingIntent.OtherNameChanged(name)) } else null,
                sync = sync,
                label = strings.illnessNameLabel,
                modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.x2),
            )
        }
    }
}
