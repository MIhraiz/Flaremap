package com.raddware.flaremap.feature.checkin.impl.form

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppBackInterceptor
import com.raddware.flaremap.core.designsystem.AppBanner
import com.raddware.flaremap.core.designsystem.AppBannerDismiss
import com.raddware.flaremap.core.designsystem.AppDivider
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppModalClose
import com.raddware.flaremap.core.designsystem.AppModalForm
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.BusyPrimaryAppButton
import com.raddware.flaremap.core.designsystem.OnCardAppButton
import com.raddware.flaremap.core.designsystem.PrimaryAppButton
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.ui.EmptyState
import com.raddware.flaremap.core.ui.EmptyStateAction
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.checkin.impl.CheckInStrings
import com.raddware.flaremap.feature.checkin.impl.currentCheckInStrings

/**
 * The check-in (SPEC B1; check-in design 06, with `REVIEW.md` section 7): a form in the modal the entry's role gives
 * it, so its title row and Close are there in every phase, with the phase drawn through `ScreenStateLayout` in its body
 * (UI-06). The form is the illnesses' chips and, for each selected one, its metrics; Save stays under it, below a line.
 * A failure with the form shown is a banner at its top (UI-16).
 *
 * Save is off while a note's typing has not reached State (UI-12), and a back counts that typing as a change. While a
 * back would not simply leave ([backAction]), every back, the host's included (the system's, Escape, the scrim, a
 * sheet drag), reaches the Back intent through [AppBackInterceptor] (MVI-11). Discarding asks first (UI-11).
 */
@Composable
internal fun CheckInScreen(state: CheckInState, onIntent: (CheckInIntent) -> Unit, modifier: Modifier = Modifier) {
    val strings = currentCheckInStrings()
    val notes = remember { NoteSyncs() }
    val back = { onIntent(CheckInIntent.Back(pendingInput = !notes.areSettled)) }
    AppBackInterceptor(
        enabled = state.backAction(pendingInput = !notes.areSettled) != CheckInBack.Leave,
        onBack = back,
    )
    AppModalForm(
        title = state.title(strings),
        close = AppModalClose(strings.close, back),
        footer = { if (state.phase is ScreenPhase.Content) CheckInFooter(state, notes, onIntent) },
        modifier = modifier,
    ) {
        ScreenStateLayout(
            phase = state.phase,
            onRetry = { onIntent(CheckInIntent.Load) },
            slots = ScreenStateSlots(empty = { NoIllness(onIntent) }, error = checkInErrorSlot(onIntent)),
        ) {
            CheckInContent(state, notes, onIntent)
        }
    }
    CheckInDialogs(state, onIntent)
}

private fun CheckInState.title(strings: CheckInStrings): String = when {
    person == null -> strings.title
    person.isMe -> strings.howAreYou
    else -> strings.howIs(person.name)
}

/** Save under its line, or while it runs the busy button saying "Saving". */
@Composable
private fun CheckInFooter(state: CheckInState, notes: NoteSyncs, onIntent: (CheckInIntent) -> Unit) {
    val strings = currentCheckInStrings()
    Column {
        AppDivider()
        val button = Modifier
            .fillMaxWidth()
            .padding(top = AppTheme.spacing.x4)
            .heightIn(min = AppTheme.spacing.modalActionHeight)
        if (state.step == CheckInStep.Saving) {
            BusyPrimaryAppButton(text = strings.saving, modifier = button)
        } else {
            PrimaryAppButton(
                text = strings.save,
                // Judged again at the tap: typing in this same event is not in the State this was drawn from.
                onClick = { if (notes.areSettled) onIntent(CheckInIntent.Save) },
                modifier = button,
                enabled = state.canSave && notes.areSettled,
            )
        }
    }
}

@Composable
private fun NoIllness(onIntent: (CheckInIntent) -> Unit) {
    val strings = currentCheckInStrings()
    EmptyState(
        message = strings.empty,
        action = EmptyStateAction(
            strings.addIllness,
            onClick = { onIntent(CheckInIntent.AddIllness) },
            icon = AppIcons.Add,
        ),
    )
}

@Composable
private fun CheckInContent(state: CheckInState, notes: NoteSyncs, onIntent: (CheckInIntent) -> Unit) {
    Column {
        state.error?.let { CheckInErrorBanner(it, onIntent) }
        IllnessChoice(state, onIntent)
        IllnessSections(state, notes, onIntent)
    }
}

/**
 * The banner of [error], scrolled into view as it comes, because Save is reached from anywhere in a long form. The
 * illnesses that stopped loading are loaded again from it; Save itself tries a failed save again.
 */
@Composable
private fun CheckInErrorBanner(error: CheckInError, onIntent: (CheckInIntent) -> Unit) {
    val strings = currentCheckInStrings()
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(error) { view.bringIntoView() }
    AppBanner(
        title = when (error) {
            CheckInError.SaveFailed -> strings.saveFailed
            is CheckInError.EntryTaken -> strings.entryTaken(error.illness)
            CheckInError.RefreshFailed -> strings.didNotUpdate
        },
        dismiss = AppBannerDismiss(strings.dismiss) { onIntent(CheckInIntent.DismissError) },
        modifier = Modifier
            .bringIntoViewRequester(view)
            .fillMaxWidth()
            .padding(bottom = AppTheme.spacing.x4),
        action = if (error == CheckInError.RefreshFailed) {
            {
                OnCardAppButton(
                    strings.tryAgain,
                    onClick = { onIntent(CheckInIntent.Load) },
                    leadingIcon = AppIcons.Retry,
                )
            }
        } else {
            null
        },
    )
}

/** The check-in's error slot: its own failures in its own words, each with the action that fits it (UI-16). */
internal fun checkInErrorSlot(
    onIntent: (CheckInIntent) -> Unit,
): @Composable (error: ScreenError, onRetry: () -> Unit) -> Unit = specificErrorSlot<CheckInFailure> { failure ->
    val strings = currentCheckInStrings()
    when (failure) {
        CheckInFailure.DidNotLoad -> ErrorState(
            message = strings.didNotLoad,
            action = ErrorStateAction(
                strings.tryAgain,
                onClick = { onIntent(CheckInIntent.Load) },
                icon = AppIcons.Retry,
            ),
        )

        CheckInFailure.PersonGone -> ErrorState(
            message = strings.personRemoved,
            action = ErrorStateAction(strings.close, onClick = { onIntent(CheckInIntent.Back()) }),
        )
    }
}

@Preview
@Composable
private fun CheckInScreenPreview(
    @PreviewParameter(CheckInPreviewProvider::class) preview: ThemedPreviewParameter<CheckInState>,
) {
    AppPreview(preview.config) {
        CheckInScreen(state = preview.value, onIntent = {})
    }
}
