package com.raddware.flaremap.feature.checkin.impl.form

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.designsystem.AppBristolInput
import com.raddware.flaremap.core.designsystem.AppBristolTexts
import com.raddware.flaremap.core.designsystem.AppCountOptions
import com.raddware.flaremap.core.designsystem.AppCountStepper
import com.raddware.flaremap.core.designsystem.AppCountTexts
import com.raddware.flaremap.core.designsystem.AppDurationChips
import com.raddware.flaremap.core.designsystem.AppDurationChoice
import com.raddware.flaremap.core.designsystem.AppDurationTexts
import com.raddware.flaremap.core.designsystem.AppMetricInputOptions
import com.raddware.flaremap.core.designsystem.AppSeverityInput
import com.raddware.flaremap.core.designsystem.AppSeverityTexts
import com.raddware.flaremap.core.designsystem.AppYesNoChips
import com.raddware.flaremap.core.designsystem.AppYesNoTexts
import com.raddware.flaremap.core.designsystem.DurationPresetMinutes
import com.raddware.flaremap.core.ui.DebouncedNoteField
import com.raddware.flaremap.core.ui.rememberInputSync
import com.raddware.flaremap.feature.checkin.impl.currentCheckInStrings

/** The input of [metric]'s type, off while the form takes no changes. Every type is placed here (MVI-03). */
@Composable
internal fun MetricInput(
    state: CheckInState,
    metric: CheckInMetric,
    notes: NoteSyncs,
    onIntent: (CheckInIntent) -> Unit,
) {
    val value = state.form.values[metric.id]
    val isEnabled = state.isEditable
    val change = { new: ReadingValue -> onIntent(CheckInIntent.ChangeValue(metric.id, new)) }
    when (metric.type) {
        MetricType.Scale -> SeverityMetric(metric, value, isEnabled, change)

        MetricType.YesNo -> YesNoMetric(metric, value, isEnabled, change)

        MetricType.Count -> CountMetric(metric, value, isEnabled, change)

        MetricType.Duration -> DurationMetric(metric, value, isEnabled) { choice ->
            when (choice) {
                is AppDurationChoice.Preset -> change(numberValue(choice.minutes))
                AppDurationChoice.Other -> onIntent(CheckInIntent.InputInvalid(metric.id, isInvalid = false))
            }
        }

        MetricType.Bristol -> BristolMetric(metric, value, isEnabled, change)

        MetricType.Note -> NoteMetric(state, metric, notes, onIntent)

        // Not offered until row 4 of the plan (S1127).
        MetricType.BodyArea, MetricType.Photo -> Unit
    }
}

@Composable
private fun SeverityMetric(
    metric: CheckInMetric,
    value: ReadingValue?,
    isEnabled: Boolean,
    onChange: (ReadingValue) -> Unit,
) {
    val inputs = currentCheckInStrings().inputs
    AppSeverityInput(
        value = value.asNumber,
        onValueChange = { onChange(numberValue(it)) },
        texts = AppSeverityTexts(
            name = metric.name,
            none = inputs.none,
            decrease = inputs.lower,
            increase = inputs.higher,
            empty = inputs.noValue,
            value = inputs::severity,
            band = inputs::severityBand,
        ),
        modifier = Modifier.fillMaxWidth(),
        options = AppMetricInputOptions(enabled = isEnabled),
    )
}

@Composable
private fun YesNoMetric(
    metric: CheckInMetric,
    value: ReadingValue?,
    isEnabled: Boolean,
    onChange: (ReadingValue) -> Unit,
) {
    val inputs = currentCheckInStrings().inputs
    AppYesNoChips(
        value = value.asAnswer,
        onValueChange = { onChange(answerValue(it)) },
        texts = AppYesNoTexts(metric.name, inputs.yes, inputs.no),
        options = AppMetricInputOptions(enabled = isEnabled),
    )
}

@Composable
private fun CountMetric(
    metric: CheckInMetric,
    value: ReadingValue?,
    isEnabled: Boolean,
    onChange: (ReadingValue) -> Unit,
) {
    val inputs = currentCheckInStrings().inputs
    val count = value.asNumber
    AppCountStepper(
        count = count,
        onCountChange = { onChange(numberValue(it)) },
        texts = AppCountTexts(
            name = metric.name,
            decrease = inputs.fewer,
            increase = inputs.more,
            value = count?.let { inputs.count(it, metric.unit) } ?: inputs.noValue,
            empty = inputs.noValue,
            unit = metric.unit,
        ),
        options = AppCountOptions(enabled = isEnabled),
    )
}

/** A value that is no chip's is shown on the last chip ("45 min"), in place of "Other" (S1023). */
@Composable
private fun DurationMetric(
    metric: CheckInMetric,
    value: ReadingValue?,
    isEnabled: Boolean,
    onChoose: (AppDurationChoice) -> Unit,
) {
    val inputs = currentCheckInStrings().inputs
    val minutes = value.asNumber
    AppDurationChips(
        minutes = minutes,
        onChoose = onChoose,
        texts = AppDurationTexts(
            name = metric.name,
            other = minutes?.takeUnless { it in DurationPresetMinutes }?.let(inputs::duration) ?: inputs.otherDuration,
            presetLabel = inputs::duration,
        ),
        options = AppMetricInputOptions(enabled = isEnabled),
    )
}

@Composable
private fun BristolMetric(
    metric: CheckInMetric,
    value: ReadingValue?,
    isEnabled: Boolean,
    onChange: (ReadingValue) -> Unit,
) {
    AppBristolInput(
        type = value.asNumber,
        onTypeChange = { onChange(numberValue(it)) },
        texts = AppBristolTexts(metric.name, currentCheckInStrings().inputs::bristolType),
        options = AppMetricInputOptions(enabled = isEnabled),
    )
}

/**
 * A note, whose field keeps its own text (UI-12). "Clear" and "Same as last time" give it a new revision, so it is
 * filled again; typing carries the revision it was made in, so what the replaced field still sends is dropped.
 */
@Composable
private fun NoteMetric(
    state: CheckInState,
    metric: CheckInMetric,
    notes: NoteSyncs,
    onIntent: (CheckInIntent) -> Unit,
) {
    val report = { isPending: Boolean -> onIntent(CheckInIntent.InputPending(metric.id, isPending)) }
    val sync = rememberInputSync(onEdit = report)
    DisposableEffect(sync, notes) {
        notes.add(sync)
        onDispose { notes.remove(sync) }
    }
    val hasStalePending = metric.id in state.pendingMetrics && sync.isSettled
    SideEffect { if (hasStalePending) report(false) }
    val revision = state.noteRevision(metric.id)
    key(revision) {
        DebouncedNoteField(
            value = state.form.values[metric.id].asText,
            onValueChange = if (state.isEditable) {
                { onIntent(CheckInIntent.ChangeNote(metric.id, it, revision)) }
            } else {
                null
            },
            sync = sync,
            label = currentCheckInStrings().inputs.note,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
