package com.raddware.flaremap.feature.settings.impl.stored

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.data.inventory.ExportProgress
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppCountRow
import com.raddware.flaremap.core.designsystem.AppIconSource
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppNote
import com.raddware.flaremap.core.designsystem.AppNoteAction
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppProgressIndicator
import com.raddware.flaremap.core.designsystem.AppProgressIndicatorSize
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.AppTopBarBack
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.localization.groupedNumber
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.platform.DataPlace
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.settings.impl.SettingsStrings
import com.raddware.flaremap.feature.settings.impl.currentSettingsStrings

/**
 * What is stored (SPEC I3; settings design, `stored-content`, `-loading`, `-exporting`, `-failed`): the top bar with
 * Back, then the phase through `ScreenStateLayout` (UI-06). Content is a row per kind of record with its count, where
 * the data is (16-b7), "Export everything", and what an export is (S898). While an export runs the button is off and
 * the line under it says how far the reading is; one that did not finish leaves a note with "Try again". Where files
 * cannot be saved a note replaces the button (S886, ARCH-02). [StoredState.notices] is sent as a toast by the entry,
 * not drawn here.
 */
@Composable
internal fun StoredScreen(state: StoredState, onIntent: (StoredIntent) -> Unit, modifier: Modifier = Modifier) {
    val strings = currentSettingsStrings()
    Column(modifier = modifier.fillMaxSize()) {
        AppTopBar(
            title = strings.stored.title,
            back = AppTopBarBack(strings.back) { onIntent(StoredIntent.Back) },
        )
        ScreenStateLayout(
            phase = state.phase,
            onRetry = { onIntent(StoredIntent.Retry) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            slots = ScreenStateSlots(error = storedErrorSlot(strings) { onIntent(StoredIntent.Retry) }),
        ) {
            StoredContent(state, onIntent)
        }
    }
}

/** The rows, then the export. They keep clear of the side system bars and scroll above the bottom one. */
@Composable
private fun StoredContent(state: StoredState, onIntent: (StoredIntent) -> Unit) {
    val strings = currentSettingsStrings()
    val spacing = AppTheme.spacing
    val sideBars = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    Column(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(sideBars).verticalScroll(rememberScrollState()),
    ) {
        for (category in StoredCategory.entries) {
            AppCountRow(
                title = category.label(strings.stored),
                count = groupedNumber(state.counts.of(category)),
                icon = category.icon(),
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = spacing.x4, vertical = spacing.x2),
            verticalArrangement = Arrangement.spacedBy(spacing.x4),
        ) {
            SmallLine(state.place.line(strings.stored))
            if (state.canExport) {
                ExportControl(state.export, strings, onExport = { onIntent(StoredIntent.Export) })
                SmallLine(strings.stored.exportFormat)
            } else {
                AppNote(strings.stored.exportNotAvailable)
            }
        }
    }
}

/** "Export everything" with, under it, how far a running export is or that the last one did not finish. */
@Composable
private fun ExportControl(step: ExportStep, strings: SettingsStrings, onExport: () -> Unit) {
    AppButton(
        text = strings.stored.export,
        onClick = onExport,
        enabled = step !is ExportStep.Running,
        leadingIcon = AppIcons.Export,
    )
    when (step) {
        ExportStep.Ready -> Unit

        is ExportStep.Running -> step.progress?.let { ProgressLine(it, strings.stored) }

        ExportStep.Failed ->
            AppNote(strings.stored.exportFailed, action = AppNoteAction(strings.tryAgain, AppIcons.Retry, onExport))
    }
}

/** The small indicator and "Exporting 804 of 2,100 records". */
@Composable
private fun ProgressLine(progress: ExportProgress, strings: SettingsStrings.Stored) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppProgressIndicator(contentDescription = null, size = AppProgressIndicatorSize.Small)
        AppText(
            text = strings.exporting(progress.done, progress.total),
            style = AppTheme.typography.bodyMedium,
            color = AppTheme.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun SmallLine(text: String) {
    AppText(text = text, style = AppTheme.typography.bodySmall, color = AppTheme.colors.onSurfaceVariant)
}

/**
 * The screen's error slot (UI-16): its own failure is worded, "Couldn't load what is stored" with "Try again" as
 * [retry]; a failure with no kind stays the default slot's.
 */
private fun storedErrorSlot(
    strings: SettingsStrings,
    retry: () -> Unit,
): @Composable (ScreenError, () -> Unit) -> Unit = specificErrorSlot<StoredFailure> { failure ->
    when (failure) {
        StoredFailure.DidNotLoad -> ErrorState(
            message = strings.stored.didNotLoad,
            action = ErrorStateAction(strings.tryAgain, onClick = retry, icon = AppIcons.Retry),
        )
    }
}

private fun StoredCategory.label(strings: SettingsStrings.Stored): String = when (this) {
    StoredCategory.People -> strings.people
    StoredCategory.Illnesses -> strings.illnesses
    StoredCategory.CheckIns -> strings.checkIns
    StoredCategory.Meals -> strings.meals
    StoredCategory.Sleep -> strings.sleep
    StoredCategory.Treatments -> strings.treatments
}

private fun StoredCategory.icon(): AppIconSource = when (this) {
    StoredCategory.People -> AppIcons.People
    StoredCategory.Illnesses -> AppIcons.Illnesses
    StoredCategory.CheckIns -> AppIcons.Scale
    StoredCategory.Meals -> AppIcons.Meal
    StoredCategory.Sleep -> AppIcons.Sleep
    StoredCategory.Treatments -> AppIcons.Medication
}

/** Where the data is, worded per platform (16-b7). */
private fun DataPlace.line(strings: SettingsStrings.Stored): String = when (this) {
    DataPlace.PhoneOnly -> strings.onPhoneOnly
    DataPlace.PhoneAndItsBackups -> strings.onPhoneAndItsBackups
    DataPlace.ComputerAndItsBackups -> strings.onComputerAndItsBackups
}

@Preview
@Composable
private fun StoredScreenPreview(
    @PreviewParameter(StoredPreviewProvider::class) preview: ThemedPreviewParameter<StoredState>,
) {
    AppPreview(preview.config) {
        StoredScreen(state = preview.value, onIntent = {})
    }
}
