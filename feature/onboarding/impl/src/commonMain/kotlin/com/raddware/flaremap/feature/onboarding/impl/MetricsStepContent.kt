package com.raddware.flaremap.feature.onboarding.impl

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.designsystem.AppIconSource
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppMetricRowContent
import com.raddware.flaremap.core.designsystem.AppMetricSwitchRow
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme

/**
 * The metrics step under its title: for each stored illness with metrics, its name with "Required" at the end, then
 * its metrics, each with its "Required" switch (onboarding drafts). Off while the step stores.
 */
@Composable
internal fun MetricsStepContent(
    answer: MetricsAnswer,
    enabled: Boolean,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentOnboardingStrings()
    Column(modifier.padding(top = AppTheme.spacing.x2)) {
        answer.groups.forEach { group ->
            key(group.illness.id) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.x4, bottom = AppTheme.spacing.x1),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    AppText(
                        text = group.illness.name,
                        modifier = Modifier.weight(1f).semantics { heading() },
                        style = AppTheme.typography.titleMedium,
                    )
                    AppText(
                        text = strings.required,
                        style = AppTheme.typography.labelMedium,
                        color = AppTheme.colors.onSurfaceVariant,
                    )
                }
                group.metrics.forEach { metric ->
                    key(metric.id) { MetricSwitch(metric, enabled, onIntent) }
                }
            }
        }
    }
}

@Composable
private fun MetricSwitch(metric: Metric, enabled: Boolean, onIntent: (OnboardingIntent) -> Unit) {
    val strings = currentOnboardingStrings()
    AppMetricSwitchRow(
        content = AppMetricRowContent(
            title = metric.name,
            line = strings.metricLine(metric.type, metric.direction, metric.unit),
            typeIcon = metric.type.icon(),
            requiredLabel = metric.name,
            required = metric.required,
        ),
        onRequiredChange = { onIntent(OnboardingIntent.RequiredChanged(metric.id, it)) },
        stateDescription = if (metric.required) strings.required else strings.notRequired,
        enabled = enabled,
    )
}

/** The icon of a metric of this type, as in the illness editor. */
private fun MetricType.icon(): AppIconSource = when (this) {
    MetricType.Scale -> AppIcons.Scale
    MetricType.YesNo -> AppIcons.YesNo
    MetricType.Count -> AppIcons.Count
    MetricType.Duration -> AppIcons.Duration
    MetricType.Bristol -> AppIcons.Bristol
    MetricType.BodyArea -> AppIcons.BodyArea
    MetricType.Photo -> AppIcons.Camera
    MetricType.Note -> AppIcons.Note
}
