package com.raddware.flaremap.feature.people.impl.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppDialog
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.DestructiveAppButton
import com.raddware.flaremap.feature.people.impl.currentPeopleStrings

/** The question the State asks, if any: what goes and that it stays gone, or what is dropped (UI-11). */
@Composable
internal fun PersonEditorDialogs(state: PersonEditorState, onIntent: (PersonEditorIntent) -> Unit) {
    val strings = currentPeopleStrings()
    val dismiss = { onIntent(PersonEditorIntent.DismissConfirm) }
    when (val confirm = state.confirm) {
        null -> Unit

        PersonEditorConfirm.DeletePerson -> AppDialog(
            title = strings.deleteTitle(state.loaded.name),
            closeLabel = strings.close,
            onDismissRequest = dismiss,
        ) {
            AppText(strings.deleteBody(state.loaded.name))
            Answers(
                keep = strings.cancel to dismiss,
                go = strings.delete to { onIntent(PersonEditorIntent.ConfirmDelete) },
            )
        }

        is PersonEditorConfirm.ReplaceMe -> AppDialog(
            title = strings.replaceMeTitle,
            closeLabel = strings.close,
            onDismissRequest = dismiss,
        ) {
            // The name known when the question was asked, so it never changes or goes blank while the dialog is open.
            AppText(strings.replaceMeBody(confirm.otherMe))
            Answers(
                keep = strings.cancel to dismiss,
                go = strings.replaceMe to { onIntent(PersonEditorIntent.ConfirmReplaceMe) },
            )
        }

        PersonEditorConfirm.DiscardChanges -> AppDialog(
            title = strings.discardTitle,
            closeLabel = strings.close,
            onDismissRequest = dismiss,
        ) {
            AppText(strings.discardBody)
            Answers(
                keep = strings.keepEditing to dismiss,
                go = strings.discard to { onIntent(PersonEditorIntent.ConfirmDiscard) },
            )
        }
    }
}

/** A question's two answers: the tonal one that keeps things, then the `error` one that does the thing. */
@Composable
private fun Answers(keep: Pair<String, () -> Unit>, go: Pair<String, () -> Unit>) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.x4),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2, Alignment.End),
    ) {
        AppButton(text = keep.first, onClick = keep.second)
        DestructiveAppButton(text = go.first, onClick = go.second)
    }
}
