package com.raddware.flaremap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppIconSource
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import com.raddware.flaremap.core.designsystem.BusyAppButton
import com.raddware.flaremap.core.designsystem.BusyPrimaryAppButton
import com.raddware.flaremap.core.designsystem.PrimaryAppButton
import com.raddware.flaremap.core.ui.LoadingIndicatorDelay
import kotlinx.coroutines.delay

/** Whether what [button] does runs now. */
internal fun StartErrorState.isRunning(button: StartErrorButton): Boolean = when (button) {
    StartErrorButton.TryAgain -> isRetrying
    StartErrorButton.SaveCopy -> work == StartErrorWork.Saving
    StartErrorButton.Report, StartErrorButton.UpdateApp -> false
}

/** One of the cause's buttons: the filled one if it [isMain], and saying what it does while it [isRunning]. */
@Composable
internal fun StartErrorAction(
    button: StartErrorButton,
    isMain: Boolean,
    isRunning: Boolean,
    onIntent: (StartErrorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val label = if (isShownBusy(isRunning)) button.busyLabel(strings.shell.startError) else null
    val onClick = { onIntent(button.intent) }
    val wide = modifier.fillMaxWidth()
    when {
        label != null && isMain -> BusyPrimaryAppButton(label, wide)
        label != null -> BusyAppButton(label, wide)
        isMain -> PrimaryAppButton(button.label(strings), onClick, wide, leadingIcon = button.icon)
        else -> AppButton(button.label(strings), onClick, wide, leadingIcon = button.icon)
    }
}

/**
 * Whether something that [isRunning] shows as busy: after the same short delay as a screen that loads, so a fast one
 * does not flash (UI-06). A tap before that is ignored where it lands (MVI-12). A preview shows it at once.
 */
@Composable
internal fun isShownBusy(isRunning: Boolean): Boolean {
    var isLate by remember(isRunning) { mutableStateOf(false) }
    LaunchedEffect(isRunning) {
        if (isRunning) {
            delay(LoadingIndicatorDelay)
            isLate = true
        }
    }
    return isRunning && (isLate || LocalInspectionMode.current)
}

/**
 * The buttons of the question and of the report's sheet, outside what scrolls above them: one under the other on a
 * phone, in a row at the end on a wider window, where labels too long for one row wrap. [buttons] gives each of them
 * the modifier it is passed.
 */
@Composable
internal fun StartErrorModalActions(modifier: Modifier = Modifier, buttons: @Composable (Modifier) -> Unit) {
    val spacing = AppTheme.spacing
    val least = Modifier.heightIn(min = spacing.modalActionHeight)
    val isPhone = AppTheme.windowSize == AppWindowSize.Compact
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(top = spacing.x4),
        horizontalArrangement = Arrangement.spacedBy(spacing.x2, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(spacing.x2),
        maxItemsInEachRow = if (isPhone) 1 else Int.MAX_VALUE,
    ) {
        buttons(if (isPhone) least.fillMaxWidth() else least)
    }
}

private val StartErrorButton.intent: StartErrorIntent
    get() = when (this) {
        StartErrorButton.TryAgain -> StartErrorIntent.TryAgain
        StartErrorButton.Report -> StartErrorIntent.OpenReport
        StartErrorButton.SaveCopy -> StartErrorIntent.SaveCopy
        StartErrorButton.UpdateApp -> StartErrorIntent.UpdateApp
    }

private fun StartErrorButton.label(strings: AppStrings): String = when (this) {
    StartErrorButton.TryAgain -> strings.ui.retry
    StartErrorButton.Report -> strings.shell.startError.report.title
    StartErrorButton.SaveCopy -> strings.shell.startError.saveCopy
    StartErrorButton.UpdateApp -> strings.shell.startError.updateApp
}

/** `null` for a button that is never busy. */
private fun StartErrorButton.busyLabel(texts: ShellStrings.StartError): String? = when (this) {
    StartErrorButton.TryAgain -> texts.tryingAgain
    StartErrorButton.SaveCopy -> texts.saving
    StartErrorButton.Report, StartErrorButton.UpdateApp -> null
}

private val StartErrorButton.icon: AppIconSource?
    get() = when (this) {
        StartErrorButton.TryAgain -> AppIcons.Retry
        StartErrorButton.Report -> AppIcons.Note
        StartErrorButton.SaveCopy -> AppIcons.Export
        StartErrorButton.UpdateApp -> null
    }
