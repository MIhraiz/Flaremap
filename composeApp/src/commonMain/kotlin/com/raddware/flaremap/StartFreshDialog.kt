package com.raddware.flaremap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppCheckboxRow
import com.raddware.flaremap.core.designsystem.AppDialog
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppModalClose
import com.raddware.flaremap.core.designsystem.AppNote
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.BusyAppButton
import com.raddware.flaremap.core.designsystem.BusyDestructiveAppButton
import com.raddware.flaremap.core.designsystem.DestructiveAppButton

/**
 * "Start fresh?" (start-error draft, section 8; ADR 0015, decision 4): what is lost, the copy to save first and the box
 * that turns "Delete everything" on. "Cancel" stands first, so a quick tap lands on the safe answer (UI-11). While
 * everything is deleted nothing in it can be used and it cannot be closed. From a delete that did not finish on, also
 * while that is tried again, it says only that, because by then the data is not kept.
 */
@Composable
internal fun StartFreshDialog(
    question: StartFreshQuestion,
    state: StartErrorState,
    onIntent: (StartErrorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val texts = LocalAppStrings.current.shell.startError.startFresh
    AppDialog(
        title = if (question.isUnfinished) texts.unfinishedTitle else texts.title,
        close = AppModalClose(texts.close, enabled = state.work != StartErrorWork.Deleting) {
            onIntent(StartErrorIntent.CloseQuestion)
        },
        // Room around the dialog on a phone, where it is narrower than the width it asks for.
        modifier = modifier.padding(AppTheme.spacing.x6),
    ) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x3),
        ) {
            if (question.isUnfinished) {
                UnfinishedContent(question)
            } else {
                QuestionContent(question, state, onIntent)
            }
        }
        QuestionActions(question, state, onIntent)
    }
}

/** The text replaces the question under the user's hands, so a screen reader is told (A11Y-03). */
@Composable
private fun UnfinishedContent(question: StartFreshQuestion) {
    if (question.notice == StartErrorNotice.UnlockNotConfirmed) {
        StartErrorCard(question.notice, onTryAgain = null, onDismiss = null)
    }
    AppText(
        text = LocalAppStrings.current.shell.startError.startFresh.unfinishedText,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = AppTheme.colors.onSurfaceVariant,
    )
}

@Composable
private fun ColumnScope.QuestionContent(
    question: StartFreshQuestion,
    state: StartErrorState,
    onIntent: (StartErrorIntent) -> Unit,
) {
    val texts = LocalAppStrings.current.shell.startError
    val isDeleting = state.work == StartErrorWork.Deleting
    val saveCopy = { onIntent(StartErrorIntent.SaveCopy) }
    question.notice?.let { notice ->
        // The unlock was asked for the delete here, so "Try again" for a copy would be the wrong one.
        val again = saveCopy.takeIf { state.canSaveCopy && notice != StartErrorNotice.UnlockNotConfirmed }
        StartErrorCard(notice, onTryAgain = again, onDismiss = null)
    }
    AppText(texts.startFresh.text, color = AppTheme.colors.onSurfaceVariant)
    if (state.isCopySaved && isDeleting) {
        // It cannot be cancelled any more, and that a copy was saved was already spoken.
        AppNote(texts.startFresh.copyWasSavedBefore)
    } else if (state.isCopySaved) {
        AppNote(texts.startFresh.copyWasSaved, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    } else if (StartErrorButton.SaveCopy in state.buttons) {
        AppNote(texts.startFresh.saveCopyFirst)
        if (isShownBusy(state.isRunning(StartErrorButton.SaveCopy))) {
            BusyAppButton(texts.saving)
        } else {
            AppButton(texts.saveCopy, saveCopy, enabled = state.canSaveCopy, leadingIcon = AppIcons.Export)
        }
    }
    AppCheckboxRow(
        label = texts.startFresh.understood,
        checked = question.isUnderstood,
        onCheckedChange = { onIntent(StartErrorIntent.SetUnderstood(it)) },
        enabled = !isDeleting,
    )
}

/** After a failure the delete's button says "Try again"; one that did not finish cannot be cancelled any more. */
@Composable
private fun QuestionActions(
    question: StartFreshQuestion,
    state: StartErrorState,
    onIntent: (StartErrorIntent) -> Unit,
) {
    val strings = LocalAppStrings.current
    val texts = strings.shell.startError.startFresh
    val isDeleting = state.work == StartErrorWork.Deleting
    val isBusy = isShownBusy(isDeleting)
    val hasFailed = question.isUnfinished || question.notice in deleteFailures
    StartErrorModalActions { size ->
        AppButton(
            text = if (question.isUnfinished) texts.close else texts.cancel,
            onClick = { onIntent(StartErrorIntent.CloseQuestion) },
            modifier = size,
            enabled = !isDeleting,
        )
        if (isBusy) {
            BusyDestructiveAppButton(texts.deleting, size)
        } else {
            DestructiveAppButton(
                text = if (hasFailed) strings.ui.retry else texts.deleteEverything,
                onClick = { onIntent(StartErrorIntent.DeleteEverything()) },
                modifier = size,
                enabled = state.canDelete,
            )
        }
    }
}
