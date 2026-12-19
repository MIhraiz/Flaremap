package com.raddware.flaremap.feature.illnesses.impl.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.data.flare.FlareRules
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppIconSource
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppListRow
import com.raddware.flaremap.core.designsystem.AppMetricRow
import com.raddware.flaremap.core.designsystem.AppMetricRowActions
import com.raddware.flaremap.core.designsystem.AppMetricRowContent
import com.raddware.flaremap.core.designsystem.AppMetricRows
import com.raddware.flaremap.core.designsystem.AppMetricRowsScope
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings

/**
 * The metrics heading, then the metrics in their order, each row keyed by its metric so a drag survives the moves it
 * causes, or the line that there are none.
 */
@Composable
internal fun MetricsSection(
    state: IllnessEditorState,
    onIntent: (IllnessEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val editor = currentIllnessesStrings().editor
    val metrics = state.form.metrics
    Column(modifier) {
        SectionHeading(editor.metricsHeading)
        if (metrics.isEmpty()) {
            AppText(
                text = editor.noMetrics,
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colors.onSurfaceVariant,
            )
        }
        AppMetricRows {
            metrics.forEachIndexed { index, metric ->
                key(metric.key) {
                    MetricRow(
                        metric = metric,
                        position = RowPosition(isFirst = index == 0, isLast = index == metrics.lastIndex),
                        enabled = state.isEditable,
                        onIntent = onIntent,
                    )
                }
            }
        }
    }
}

/** Where a row is in the list: the first cannot move up and the last cannot move down. */
private class RowPosition(val isFirst: Boolean, val isLast: Boolean)

@Composable
private fun AppMetricRowsScope.MetricRow(
    metric: DraftMetric,
    position: RowPosition,
    enabled: Boolean,
    onIntent: (IllnessEditorIntent) -> Unit,
) {
    val editor = currentIllnessesStrings().editor
    val details = metric.details
    AppMetricRow(
        content = AppMetricRowContent(
            title = details.name,
            line = editor.metricLine(details.type, details.direction, details.unit),
            typeIcon = details.type.icon(),
            requiredLabel = editor.requiredInCheckIn(details.name),
            required = details.required,
        ),
        actions = AppMetricRowActions(
            handleLabel = editor.reorder(details.name),
            onMoveUp = if (position.isFirst) {
                null
            } else {
                { onIntent(IllnessEditorIntent.MoveMetric(metric.key, MetricMove.Up)) }
            },
            onMoveDown = if (position.isLast) {
                null
            } else {
                { onIntent(IllnessEditorIntent.MoveMetric(metric.key, MetricMove.Down)) }
            },
            onClick = { onIntent(IllnessEditorIntent.OpenMetric(metric.key)) },
            onRequiredChange = { onIntent(IllnessEditorIntent.RequiredChanged(metric.key, it)) },
        ),
        enabled = enabled,
    )
}

/** The icon of a metric of this type, in its row and in the type choice. */
internal fun MetricType.icon(): AppIconSource = when (this) {
    MetricType.Scale -> AppIcons.Scale
    MetricType.YesNo -> AppIcons.YesNo
    MetricType.Count -> AppIcons.Count
    MetricType.Duration -> AppIcons.Duration
    MetricType.Bristol -> AppIcons.Bristol
    MetricType.BodyArea -> AppIcons.BodyArea
    MetricType.Photo -> AppIcons.Camera
    MetricType.Note -> AppIcons.Note
}

@Composable
internal fun AddMetricButton(enabled: Boolean, onIntent: (IllnessEditorIntent) -> Unit, modifier: Modifier = Modifier) {
    AppButton(
        text = currentIllnessesStrings().editor.addMetric,
        onClick = { onIntent(IllnessEditorIntent.AddMetric) },
        modifier = modifier.padding(top = AppTheme.spacing.x2),
        enabled = enabled,
        leadingIcon = AppIcons.Add,
    )
}

/** The good-day line, and for a saved illness the flare threshold's row (owner, 2026-12-18, S800, S801). */
@Composable
internal fun GoodDayAndThreshold(
    state: IllnessEditorState,
    onIntent: (IllnessEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val editor = currentIllnessesStrings().editor
    Column(modifier.fillMaxWidth()) {
        AppText(
            text = editor.goodDay,
            modifier = Modifier.padding(top = AppTheme.spacing.x4),
            style = AppTheme.typography.bodyMedium,
            color = AppTheme.colors.onSurfaceVariant,
        )
        if (state.hasThreshold && !state.archived) {
            AppListRow(
                title = editor.flareThreshold,
                onClick = { onIntent(IllnessEditorIntent.OpenThreshold) },
                modifier = Modifier.padding(top = AppTheme.spacing.x2),
                line = editor.suggestedAtOrHigher(FlareRules.THRESHOLD_WITHOUT_BASELINE.toInt()),
            )
        }
    }
}
