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
import com.raddware.flaremap.core.designsystem.PrimaryAppButton

/**
 * The offer of the last run's crash record, a dialog over Today (follow-ups design F2, Q6): filled "View report", tonal
 * "Dismiss", and the Close button in its title row (S540), which keeps the record for the next start.
 */
@Composable
internal fun CrashOfferDialog(
    state: CrashOfferState,
    onIntent: (CrashOfferIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current.shell.crashOffer
    val close = { onIntent(CrashOfferIntent.Close) }
    AppDialog(title = strings.title, closeLabel = strings.close, onDismissRequest = close, modifier = modifier) {
        AppText(if (state.isDesktop) strings.bodyDesktop else strings.bodyPhone)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.x4),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2, Alignment.End),
        ) {
            AppButton(text = strings.dismiss, onClick = { onIntent(CrashOfferIntent.Dismiss) })
            PrimaryAppButton(text = strings.viewReport, onClick = { onIntent(CrashOfferIntent.ViewReport) })
        }
    }
}
