package com.raddware.flaremap.feature.illnesses.impl.metric

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppBackInterceptor
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppModalClose
import com.raddware.flaremap.core.designsystem.AppModalForm
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppSwitch
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.PrimaryAppButton
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.ui.DebouncedTextField
import com.raddware.flaremap.core.ui.FieldLabel
import com.raddware.flaremap.core.ui.InputSync
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.rememberInputSync
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.illnesses.impl.IllnessesStrings
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings

/**
 * The metric editor (SPEC A2; illness profiles design, `HANDOFF.md` section 2; its `metric-*` frames are not in the
 * repository, so it is built from the text; S854): a modal over the illness editor's full screen, a bottom sheet in a
 * compact window and a 560dp dialog in any other (owner, 2026-12-19, S850). The form is the name, the eight types, the
 * unit and "In charts" where the type has them, "Required in check-in", "Remove metric" for one the draft has, and
 * Save at the bottom.
 *
 * The name and the unit keep their own typing (UI-12): Save waits for both, for a name and for one no other metric
 * has. While a back would not simply leave ([backAction]), every back, the host's included, reaches the Back intent
 * through [AppBackInterceptor] (MVI-11). With the illness editor's request gone the sheet is empty under a dialog that
 * says so (S855), the editor's own failure (UI-16).
 */
@Composable
internal fun MetricEditorScreen(
    state: MetricEditorState,
    onIntent: (MetricEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentIllnessesStrings()
    val sync = rememberInputSync(
        onSubmit = { if (state.answer != null) onIntent(MetricEditorIntent.Save) },
        onEdit = { isPending -> onIntent(MetricEditorIntent.InputPending(isPending)) },
    )
    val hasStalePending = state.hasPendingInput && sync.isSettled
    SideEffect { if (hasStalePending) onIntent(MetricEditorIntent.InputPending(isPending = false)) }
    val back = { onIntent(MetricEditorIntent.Back(pendingInput = !sync.isSettled)) }
    val intercepts = state.backAction(pendingInput = !sync.isSettled) != MetricEditorBack.Leave
    AppBackInterceptor(enabled = intercepts, onBack = back)
    AppModalForm(
        title = titleOf(state, strings.metricEditor),
        close = AppModalClose(strings.close, back),
        footer = {
            if (state.phase is ScreenPhase.Content) {
                PrimaryAppButton(
                    text = strings.editor.save,
                    onClick = sync::submit,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = sync.isSettled && state.answer != null && !state.finished,
                )
            }
        },
        modifier = modifier,
    ) {
        ScreenStateLayout(
            phase = state.phase,
            onRetry = { onIntent(MetricEditorIntent.Load) },
            slots = ScreenStateSlots(
                error = specificErrorSlot<MetricEditorFailure> { failure ->
                    when (failure) {
                        MetricEditorFailure.RequestLost -> RequestLostDialog(onIntent)
                    }
                },
            ),
        ) {
            MetricEditorFields(state, sync, onIntent)
        }
    }
    MetricEditorDialogs(state.question, onIntent)
}

/** "New metric" or "Edit metric" once that is known; with nothing loaded, a title that says neither (S864). */
private fun titleOf(state: MetricEditorState, strings: IllnessesStrings.MetricEditor): String = when (state.phase) {
    ScreenPhase.Loading, ScreenPhase.Empty, is ScreenPhase.Error -> strings.loadingTitle
    is ScreenPhase.Content -> if (state.isNew) strings.newTitle else strings.editTitle
}

@Composable
private fun MetricEditorFields(state: MetricEditorState, sync: InputSync, onIntent: (MetricEditorIntent) -> Unit) {
    val strings = currentIllnessesStrings()
    val metric = strings.metricEditor
    val form = state.form
    Column {
        DebouncedTextField(
            value = form.name,
            onValueChange = { onIntent(MetricEditorIntent.NameChanged(it)) },
            sync = sync,
            label = FieldLabel(strings.editor.nameLabel, metric.nameTaken.takeIf { state.isNameTaken }),
            modifier = Modifier.fillMaxWidth(),
        )
        TypeChoice(form.type, onIntent)
        if (state.earlierEntriesKeep == EarlierEntriesKeep.Type) EarlierEntriesLine(metric.earlierEntriesKeepType)
        if (form.type.hasUnit) {
            DebouncedTextField(
                value = form.unit,
                onValueChange = { onIntent(MetricEditorIntent.UnitChanged(it)) },
                sync = sync,
                label = metric.unitLabel,
                modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.x4),
            )
        }
        if (state.earlierEntriesKeep == EarlierEntriesKeep.Unit) EarlierEntriesLine(metric.earlierEntriesKeepUnit)
        if (form.type.hasDirection) DirectionChoice(form.direction, onIntent)
        AppSwitch(
            checked = form.required,
            onCheckedChange = { onIntent(MetricEditorIntent.RequiredChanged(it)) },
            label = metric.requiredInCheckIn,
            modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.x4),
        )
        if (state.canRemove) {
            AppButton(
                text = metric.removeMetric,
                onClick = { onIntent(MetricEditorIntent.AskRemove) },
                modifier = Modifier.padding(top = AppTheme.spacing.x4),
                leadingIcon = AppIcons.Delete,
            )
        }
    }
}

@Preview
@Composable
private fun MetricEditorScreenPreview(
    @PreviewParameter(MetricEditorPreviewProvider::class) preview: ThemedPreviewParameter<MetricEditorState>,
) {
    AppPreview(preview.config) {
        MetricEditorScreen(state = preview.value, onIntent = {})
    }
}
