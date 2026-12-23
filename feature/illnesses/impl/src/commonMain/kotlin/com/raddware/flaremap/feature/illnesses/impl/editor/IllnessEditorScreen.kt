package com.raddware.flaremap.feature.illnesses.impl.editor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppBackInterceptor
import com.raddware.flaremap.core.designsystem.AppBanner
import com.raddware.flaremap.core.designsystem.AppBannerDismiss
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppIconButton
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.BusyPrimaryAppButton
import com.raddware.flaremap.core.designsystem.PrimaryAppButton
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.designsystem.appReadableWidth
import com.raddware.flaremap.core.ui.DebouncedTextField
import com.raddware.flaremap.core.ui.FormFocus
import com.raddware.flaremap.core.ui.InputSync
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.rememberFormFocus
import com.raddware.flaremap.core.ui.rememberInputSync
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.illnesses.impl.IllnessesStrings
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings

/**
 * The illness editor (SPEC A2; illness profiles design 04): a full screen at every window size (owner, 2026-12-19,
 * S850), so the metric editor opens as a modal over a screen and never over another modal. Its top bar, with the title
 * and Close, is there in every phase, and the phase is drawn through `ScreenStateLayout` under it (UI-06). Its own
 * failures are worded by [IllnessEditorFailureState] (UI-16). The form is a name, a colour, a shape, the metrics with
 * "Add metric", the good-day line, the flare threshold and "Archive illness" for a saved illness; it scrolls over
 * Save, which stays at the bottom, above the keyboard. A failed write is a banner at the top (`DESIGN_SYSTEM.md`
 * section 11). An archived illness is read-only (04-b4, S812): the archived line and "Restore" first, then the form
 * disabled, its metrics without actions, and no Save; while Save runs, the form is disabled and Save is the busy
 * button, and the form keeps the keyboard focus it had (S1252). Save and the name's keyboard action go through the
 * [InputSync] (UI-12), and a back while the field holds typing counts it as a change; State is told of that typing too,
 * for a navigation that takes the editor away (S999). While a back would not simply leave ([backAction]), every back,
 * the host's included, reaches the Back intent through [AppBackInterceptor] (MVI-11). Archiving and discarding each ask
 * first (UI-11).
 */
@Composable
internal fun IllnessEditorScreen(
    state: IllnessEditorState,
    onIntent: (IllnessEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentIllnessesStrings()
    val sync = rememberInputSync(
        onSubmit = { onIntent(IllnessEditorIntent.Save) },
        onEdit = { isPending -> onIntent(IllnessEditorIntent.InputPending(isPending)) },
    )
    val focus = rememberFormFocus(state.isBusy)
    val hasStalePending = state.hasPendingInput && sync.isSettled
    SideEffect { if (hasStalePending) onIntent(IllnessEditorIntent.InputPending(isPending = false)) }
    val back = { onIntent(IllnessEditorIntent.Back(pendingInput = !sync.isSettled)) }
    val intercepts = state.backAction(pendingInput = !sync.isSettled) != IllnessEditorBack.Leave
    AppBackInterceptor(enabled = intercepts, onBack = back)
    Column(modifier = modifier.then(focus.form).fillMaxSize().padding(start = AppTheme.shellStartInset)) {
        AppTopBar(
            title = state.title(strings.editor),
            actions = { AppIconButton(AppIcons.Close, contentDescription = strings.close, onClick = back) },
        )
        ScreenStateLayout(
            phase = state.phase,
            onRetry = { onIntent(IllnessEditorIntent.Load) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            slots = ScreenStateSlots(
                error = specificErrorSlot<IllnessEditorFailure> { failure ->
                    IllnessEditorFailureState(failure, onIntent)
                },
            ),
        ) {
            IllnessEditorContent(state, sync, focus, onIntent)
        }
    }
    IllnessEditorDialogs(state, onIntent)
}

private fun IllnessEditorState.title(editor: IllnessesStrings.Editor): String = when {
    illnessId == null -> editor.newTitle
    archived -> editor.archivedTitle
    else -> editor.editTitle
}

/** Save, or while it runs the busy button saying "Saving" (illness profiles design, `editor-saving`; S812). */
@Composable
private fun SaveButton(state: IllnessEditorState, sync: InputSync) {
    val editor = currentIllnessesStrings().editor
    if (state.work == IllnessEditorWork.Saving) {
        BusyPrimaryAppButton(text = editor.saving, modifier = Modifier.fillMaxWidth())
    } else {
        PrimaryAppButton(
            text = editor.save,
            onClick = sync::submit,
            modifier = Modifier.fillMaxWidth(),
            enabled = sync.isSettled && state.isNameValid && state.isEditable,
        )
    }
}

/**
 * The fields, scrolling, over Save in a bottom bar that an archived illness does not have. Both keep the screen margin
 * and clear of the side system bars, and are at most 720dp wide (owner, 2026-12-19; S998); what is at the bottom keeps
 * clear of the bottom one and of the keyboard.
 */
@Composable
private fun IllnessEditorContent(
    state: IllnessEditorState,
    sync: InputSync,
    focus: FormFocus,
    onIntent: (IllnessEditorIntent) -> Unit,
) {
    val margin = AppTheme.screenMargin
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    Column(Modifier.fillMaxSize().windowInsetsPadding(insets)) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = margin, end = margin, bottom = margin),
        ) {
            IllnessEditorFields(state, sync, focus, onIntent)
        }
        if (!state.archived) {
            Box(Modifier.padding(horizontal = margin, vertical = AppTheme.spacing.x4).appReadableWidth()) {
                SaveButton(state, sync)
            }
        }
    }
}

@Composable
private fun IllnessEditorFields(
    state: IllnessEditorState,
    sync: InputSync,
    focus: FormFocus,
    onIntent: (IllnessEditorIntent) -> Unit,
) {
    val editor = currentIllnessesStrings().editor
    Column(Modifier.appReadableWidth()) {
        state.error?.let { error ->
            AppBanner(
                title = error.message(editor),
                dismiss = AppBannerDismiss(editor.dismiss) { onIntent(IllnessEditorIntent.DismissError) },
                modifier = Modifier.fillMaxWidth().padding(bottom = AppTheme.spacing.x2),
            )
        }
        if (state.archived) ArchivedNotice(onIntent)
        // Filled again from State when the form is put back (UI-12); disabled, it shows State's name anyway.
        // Its typing carries the revision it was filled in, so typing it sends as it leaves is not applied.
        val revision = state.revision
        key(revision) {
            DebouncedTextField(
                value = state.form.name,
                onValueChange = if (state.isEditable) {
                    { onIntent(IllnessEditorIntent.NameChanged(it, revision)) }
                } else {
                    null
                },
                sync = sync,
                label = editor.nameLabel,
                modifier = Modifier.fillMaxWidth().then(focus.field),
            )
        }
        ColourChoice(state.form, state.isEditable, onIntent)
        ShapeChoice(state.form, state.isEditable, onIntent)
        MetricsSection(state, onIntent)
        if (!state.archived) AddMetricButton(state.isEditable, onIntent)
        GoodDayAndThreshold(state, onIntent)
        if (state.illnessId != null && !state.archived) {
            AppButton(
                text = editor.archiveIllness,
                onClick = { onIntent(IllnessEditorIntent.AskArchive(pendingInput = !sync.isSettled)) },
                modifier = Modifier.padding(top = AppTheme.spacing.x4),
                enabled = state.isEditable,
                leadingIcon = AppIcons.Archive,
            )
        }
    }
}

/** Each error's words (UI-16); a new error must be worded here. */
private fun IllnessEditorError.message(editor: IllnessesStrings.Editor): String = when (this) {
    IllnessEditorError.SaveFailed -> editor.saveFailed
    IllnessEditorError.NameMissing -> editor.nameMissing
    is IllnessEditorError.MetricNameTaken -> editor.metricNameRepeated(name)
    IllnessEditorError.ArchiveFailed -> editor.archiveFailed
    IllnessEditorError.RestoreFailed -> editor.restoreFailed
    IllnessEditorError.RefreshFailed -> editor.illnessDidNotUpdate
}

@Preview
@Composable
private fun IllnessEditorScreenPreview(
    @PreviewParameter(IllnessEditorPreviewProvider::class) preview: ThemedPreviewParameter<IllnessEditorState>,
) {
    AppPreview(preview.config) {
        IllnessEditorScreen(state = preview.value, onIntent = {})
    }
}
