package com.raddware.flaremap.feature.illnesses.impl.editor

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
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings

/** The question the State asks, if any: archiving the illness, or dropping the changes (UI-11). */
@Composable
internal fun IllnessEditorDialogs(state: IllnessEditorState, onIntent: (IllnessEditorIntent) -> Unit) {
    val strings = currentIllnessesStrings()
    val editor = strings.editor
    val dismiss = { onIntent(IllnessEditorIntent.DismissConfirm) }
    when (val confirm = state.confirm) {
        null -> Unit

        is IllnessEditorConfirm.Archive -> AppDialog(
            title = editor.archiveTitle(confirm.name),
            closeLabel = strings.close,
            onDismissRequest = dismiss,
        ) {
            AppText(editor.archiveBody)
            DialogAnswers(
                keep = editor.cancel to dismiss,
                go = editor.archive to { onIntent(IllnessEditorIntent.ConfirmArchive) },
            )
        }

        is IllnessEditorConfirm.Discard -> AppDialog(
            title = editor.discardTitle,
            closeLabel = strings.close,
            onDismissRequest = dismiss,
        ) {
            AppText(editor.discardBody)
            DialogAnswers(
                keep = editor.keepEditing to dismiss,
                go = editor.discard to { onIntent(IllnessEditorIntent.ConfirmDiscard) },
            )
        }
    }
}

/** A question's two answers: the tonal one that keeps things, then the `error` one that does the thing. */
@Composable
internal fun DialogAnswers(
    keep: Pair<String, () -> Unit>,
    go: Pair<String, () -> Unit>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = AppTheme.spacing.x4),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2, Alignment.End),
    ) {
        AppButton(text = keep.first, onClick = keep.second)
        DestructiveAppButton(text = go.first, onClick = go.second)
    }
}
