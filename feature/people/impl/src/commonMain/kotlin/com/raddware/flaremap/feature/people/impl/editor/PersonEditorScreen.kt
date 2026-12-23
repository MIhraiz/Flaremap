package com.raddware.flaremap.feature.people.impl.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppBackInterceptor
import com.raddware.flaremap.core.designsystem.AppBanner
import com.raddware.flaremap.core.designsystem.AppBannerDismiss
import com.raddware.flaremap.core.designsystem.AppIcon
import com.raddware.flaremap.core.designsystem.AppIconSize
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppModalClose
import com.raddware.flaremap.core.designsystem.AppModalForm
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.PrimaryAppButton
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.ui.DebouncedTextField
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.FormFocus
import com.raddware.flaremap.core.ui.InputSync
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.rememberFormFocus
import com.raddware.flaremap.core.ui.rememberInputSync
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.people.impl.PeopleStrings
import com.raddware.flaremap.feature.people.impl.currentPeopleStrings

/**
 * The person editor (SPEC A1; design 07 and `follow-ups` f11): a form in the modal the entry's role gives it, so its
 * title row and Close are there in every phase, with the phase drawn through `ScreenStateLayout` in its body (UI-06).
 * Its own failures are worded here (UI-16, S403). The form is a name, a colour, a shape and "Who is this?"
 * (owner, 2026-12-13), "Delete person" when there is a person to delete, and Save at the bottom. A failed write is the
 * failed-save banner at the top of the form (`DESIGN_SYSTEM.md` section 11). Save and the name's keyboard action go
 * through the [InputSync], so neither runs on text State does not hold yet (UI-12), and a back while the field still
 * holds typing counts it as a change. While a write runs the form is disabled (S1250) and keeps the keyboard focus it
 * had (S1252). While a back would not simply leave ([backAction]), every back, the host's included (the system's,
 * Escape, the scrim, a sheet drag), reaches the Back intent through [AppBackInterceptor] (MVI-11); otherwise the host
 * closes the editor itself. Deleting and discarding each ask first (UI-11).
 */
@Composable
internal fun PersonEditorScreen(
    state: PersonEditorState,
    onIntent: (PersonEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentPeopleStrings()
    val sync = rememberInputSync(
        onSubmit = { onIntent(PersonEditorIntent.Save) },
        onEdit = { isPending -> onIntent(PersonEditorIntent.InputPending(isPending)) },
    )
    val focus = rememberFormFocus(state.isBusy)
    val hasStalePending = state.hasPendingInput && sync.isSettled
    SideEffect { if (hasStalePending) onIntent(PersonEditorIntent.InputPending(isPending = false)) }
    val back = { onIntent(PersonEditorIntent.Back(pendingInput = !sync.isSettled)) }
    val intercepts = state.backAction(pendingInput = !sync.isSettled) != PersonEditorBack.Leave
    AppBackInterceptor(enabled = intercepts, onBack = back)
    AppModalForm(
        title = state.title(strings),
        close = AppModalClose(strings.close, back),
        footer = { if (state.phase is ScreenPhase.Content) SaveButton(state, sync) },
        modifier = modifier.then(focus.form),
    ) {
        PersonEditorBody(state, sync, focus, onIntent)
    }
    PersonEditorDialogs(state, onIntent)
}

/** "Add person" for a new person, the stored name for an existing one, and "Edit person" until that is loaded. */
private fun PersonEditorState.title(strings: PeopleStrings): String = when {
    personId == null -> strings.newPersonTitle
    loaded.name.isBlank() -> strings.editPersonTitle
    else -> loaded.name
}

@Composable
private fun SaveButton(state: PersonEditorState, sync: InputSync) {
    PrimaryAppButton(
        text = currentPeopleStrings().save,
        onClick = sync::submit,
        modifier = Modifier.fillMaxWidth(),
        enabled = sync.isSettled && state.isNameValid && state.isEditable,
    )
}

@Composable
private fun ColumnScope.PersonEditorBody(
    state: PersonEditorState,
    sync: InputSync,
    focus: FormFocus,
    onIntent: (PersonEditorIntent) -> Unit,
) {
    val strings = currentPeopleStrings()
    val retry = { onIntent(PersonEditorIntent.Load) }
    ScreenStateLayout(
        phase = state.phase,
        onRetry = retry,
        slots = ScreenStateSlots(
            error = specificErrorSlot<PersonEditorFailure> { failure ->
                when (failure) {
                    PersonEditorFailure.DidNotLoad -> ErrorState(
                        message = strings.personDidNotLoad,
                        action = ErrorStateAction(strings.tryAgain, onClick = retry, icon = AppIcons.Retry),
                    )

                    PersonEditorFailure.Removed -> ErrorState(
                        message = strings.personRemoved,
                        action = ErrorStateAction(strings.back, onClick = { onIntent(PersonEditorIntent.Back()) }),
                    )
                }
            },
        ),
    ) {
        PersonEditorFields(state, sync, focus, onIntent)
    }
}

@Composable
private fun PersonEditorFields(
    state: PersonEditorState,
    sync: InputSync,
    focus: FormFocus,
    onIntent: (PersonEditorIntent) -> Unit,
) {
    val strings = currentPeopleStrings()
    Column {
        state.error?.takeIf { it.isBanner }?.let { error ->
            AppBanner(
                title = error.message(strings),
                dismiss = AppBannerDismiss(strings.dismiss) { onIntent(PersonEditorIntent.DismissError) },
                modifier = Modifier.fillMaxWidth().padding(bottom = AppTheme.spacing.x2),
            )
        }
        DebouncedTextField(
            value = state.form.name,
            onValueChange = if (state.isEditable) { name -> onIntent(PersonEditorIntent.NameChanged(name)) } else null,
            sync = sync,
            label = strings.nameLabel,
            modifier = Modifier.fillMaxWidth().then(focus.field),
        )
        ColourChoice(state.form, state.isEditable, onIntent)
        ShapeChoice(state.form, state.isEditable, onIntent)
        RelationChoice(state.form, state.isEditable, onIntent)
        if (state.personId != null) DeleteAction(state, onIntent)
        state.error?.takeUnless { it.isBanner }?.let { InlineError(it.message(strings)) }
    }
}

/** An error under the form: `ic_warning` and its words, so it is never colour alone (A11Y-04). */
@Composable
private fun InlineError(message: String) {
    val color = AppTheme.colors.error
    Row(
        modifier = Modifier.padding(top = AppTheme.spacing.x4),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(AppIcons.Warning, contentDescription = null, tint = color, size = AppIconSize.Small)
        AppText(text = message, style = AppTheme.typography.bodyMedium, color = color)
    }
}

/** Failures of a write or a load are the failed-save banner; the two guards are lines under the form (S587). */
private val PersonEditorError.isBanner: Boolean
    get() = when (this) {
        PersonEditorError.SaveFailed, PersonEditorError.DeleteFailed, PersonEditorError.RefreshFailed -> true
        PersonEditorError.NameMissing, PersonEditorError.LastPerson, PersonEditorError.HiddenMe -> false
    }

/** Each error's words (UI-16); a new error must be worded here. */
private fun PersonEditorError.message(strings: PeopleStrings): String = when (this) {
    PersonEditorError.SaveFailed -> strings.saveFailed
    PersonEditorError.NameMissing -> strings.nameMissing
    PersonEditorError.HiddenMe -> strings.hiddenMe
    PersonEditorError.DeleteFailed -> strings.deleteFailed
    PersonEditorError.LastPerson -> strings.lastPersonReason
    PersonEditorError.RefreshFailed -> strings.didNotUpdate
}

@Preview
@Composable
private fun PersonEditorScreenPreview(
    @PreviewParameter(PersonEditorPreviewProvider::class) preview: ThemedPreviewParameter<PersonEditorState>,
) {
    AppPreview(preview.config) {
        PersonEditorScreen(state = preview.value, onIntent = {})
    }
}
