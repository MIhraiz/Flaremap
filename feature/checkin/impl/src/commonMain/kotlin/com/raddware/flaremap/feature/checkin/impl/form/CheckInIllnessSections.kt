package com.raddware.flaremap.feature.checkin.impl.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppIdentityChip
import com.raddware.flaremap.core.designsystem.AppMetricHeader
import com.raddware.flaremap.core.designsystem.AppMetricHeaderTexts
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.ui.identityOf
import com.raddware.flaremap.feature.checkin.impl.currentCheckInStrings

/** The person's illnesses as chips; several can be selected (design 06; review 06-b5). */
@Composable
internal fun IllnessChoice(state: CheckInState, onIntent: (CheckInIntent) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1),
    ) {
        state.illnesses.forEach { illness ->
            AppIdentityChip(
                identity = identityOf(illness.name, illness.accent, illness.shape),
                selected = illness.id in state.form.illnessIds,
                onClick = { onIntent(CheckInIntent.ToggleIllness(illness.id)) },
                enabled = state.isEditable,
            )
        }
    }
}

/**
 * Each selected illness: its name, "Same as last time" while it would change something (06-b1), and its metrics. Each
 * part is keyed by its id, so a note's own text stays with its metric while others come and go.
 */
@Composable
internal fun IllnessSections(
    state: CheckInState,
    notes: NoteSyncs,
    onIntent: (CheckInIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        state.selected.forEach { illness ->
            key(illness.id) {
                IllnessHeading(state, illness, onIntent)
                illness.metrics.forEach { metric ->
                    key(metric.id) {
                        MetricBlock(state, illness, metric, onIntent) { MetricInput(state, metric, notes, onIntent) }
                    }
                }
            }
        }
    }
}

@Composable
private fun IllnessHeading(state: CheckInState, illness: CheckInIllness, onIntent: (CheckInIntent) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.x4),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        AppText(
            text = illness.name,
            modifier = Modifier.semantics { heading() }.padding(vertical = AppTheme.spacing.x3),
            style = AppTheme.typography.titleSmall,
        )
        if (state.canRepeatLast(illness)) {
            AppButton(
                text = currentCheckInStrings().sameAsLastTime,
                onClick = { onIntent(CheckInIntent.RepeatLast(illness.id)) },
                enabled = state.isEditable,
                leadingIcon = AppIcons.Repeat,
            )
        }
    }
}

/** A metric's header, with where its value is from and "Clear", over its [input]. */
@Composable
private fun MetricBlock(
    state: CheckInState,
    illness: CheckInIllness,
    metric: CheckInMetric,
    onIntent: (CheckInIntent) -> Unit,
    input: @Composable () -> Unit,
) {
    val strings = currentCheckInStrings()
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.x2),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
    ) {
        AppMetricHeader(
            texts = AppMetricHeaderTexts(
                name = metric.name,
                clear = strings.inputs.clear,
                clearDescription = strings.inputs.clearMetric(metric.name),
                helper = strings.fromLastEntry.takeIf { state.isFromLastEntry(illness, metric.id) },
            ),
            hasValue = state.canClear(metric.id),
            onClear = { onIntent(CheckInIntent.ChangeValue(metric.id, null)) },
            enabled = state.isEditable,
        )
        input()
    }
}
