package com.raddware.flaremap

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
import com.raddware.flaremap.core.designsystem.AppTopLayer
import com.raddware.flaremap.core.designsystem.DestructiveAppButton

/**
 * The question of a held change while [isAsked], in an `AppTopLayer`, so it is above every sheet, dialog and pane
 * (S995). Each answer goes to the shell's Store through [onAnswer].
 */
@Composable
internal fun DiscardQuestion(isAsked: Boolean, onAnswer: (ShellIntent) -> Unit) {
    if (isAsked) {
        AppTopLayer {
            DiscardDialog(
                onDiscard = { onAnswer(ShellIntent.DiscardChanges) },
                onKeep = { onAnswer(ShellIntent.KeepEditing) },
            )
        }
    }
}

/**
 * "Discard changes?", before the user's navigation drops an editor with unsaved changes (owner, 2026-12-20, S995).
 * [onDiscard] goes on; [onKeep], which Close, Back, Escape and a tap outside call too, changes nothing.
 */
@Composable
private fun DiscardDialog(onDiscard: () -> Unit, onKeep: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current.shell
    AppDialog(
        title = strings.discardTitle,
        closeLabel = strings.closeQuestion,
        onDismissRequest = onKeep,
        modifier = modifier,
    ) {
        AppText(strings.discardBody)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.x4),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2, Alignment.End),
        ) {
            AppButton(text = strings.keepEditing, onClick = onKeep)
            DestructiveAppButton(text = strings.discard, onClick = onDiscard)
        }
    }
}
