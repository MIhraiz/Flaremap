package com.raddware.flaremap.feature.checkin.impl.form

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
import com.raddware.flaremap.feature.checkin.impl.currentCheckInStrings

/** The question the State asks, if any (UI-11). */
@Composable
internal fun CheckInDialogs(state: CheckInState, onIntent: (CheckInIntent) -> Unit, modifier: Modifier = Modifier) {
    val strings = currentCheckInStrings()
    val dismiss = { onIntent(CheckInIntent.DismissQuestion) }
    when (state.question) {
        null -> Unit

        CheckInQuestion.Discard -> AppDialog(
            title = strings.discardTitle,
            closeLabel = strings.close,
            onDismissRequest = dismiss,
            modifier = modifier,
        ) {
            AppText(strings.discardBody)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.x4),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2, Alignment.End),
            ) {
                AppButton(text = strings.keepEditing, onClick = dismiss)
                DestructiveAppButton(text = strings.discard, onClick = { onIntent(CheckInIntent.ConfirmDiscard) })
            }
        }
    }
}
