package com.raddware.flaremap.feature.settings.impl.appearance

import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppBottomSheet
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppListRow
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppRadioGroup
import com.raddware.flaremap.core.designsystem.AppRadioRow
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.AppTopBarBack
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.settings.impl.SettingsStrings
import com.raddware.flaremap.feature.settings.impl.choice.DisplaySizeChoice
import com.raddware.flaremap.feature.settings.impl.choice.LanguageChoice
import com.raddware.flaremap.feature.settings.impl.choice.MotionChoice
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.ThemeChoice
import com.raddware.flaremap.feature.settings.impl.choice.label
import com.raddware.flaremap.feature.settings.impl.currentSettingsStrings

/**
 * Appearance (settings design, F1): the "Appearance" top bar with Back, then the phase through `ScreenStateLayout`
 * (UI-06). Content is three radio groups in this order, each with a heading: Theme (System, Light, Dark), then the
 * Language row, which opens a bottom sheet (owner, 2026-12-13), Display size (Automatic, Compact, Default) and Motion
 * (System, Reduced, Full) with its helper line. A group shows its choice as chosen even when its save failed, while the
 * failure toast is open (S520). Its own failure is worded here (UI-16). [AppearanceState.notices] is sent as a toast by
 * the entry, not drawn here.
 */
@Composable
internal fun AppearanceScreen(
    state: AppearanceState,
    onIntent: (AppearanceIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val retry = { onIntent(AppearanceIntent.Retry) }
    val strings = currentSettingsStrings()
    Column(modifier = modifier.fillMaxSize()) {
        AppTopBar(title = strings.appearance, back = AppTopBarBack(strings.back) { onIntent(AppearanceIntent.Back) })
        ScreenStateLayout(
            phase = state.phase,
            onRetry = retry,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            slots = ScreenStateSlots(
                error = specificErrorSlot<AppearanceFailure> { failure ->
                    when (failure) {
                        AppearanceFailure.DidNotLoad -> ErrorState(
                            message = strings.didNotLoad,
                            action = ErrorStateAction(strings.tryAgain, onClick = retry, icon = AppIcons.Retry),
                        )
                    }
                },
            ),
        ) {
            AppearanceContent(state, onIntent)
        }
    }
}

@Composable
private fun AppearanceContent(state: AppearanceState, onIntent: (AppearanceIntent) -> Unit) {
    val strings = currentSettingsStrings()
    val sideBars = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    val choose = { change: SettingChange -> onIntent(AppearanceIntent.Choose(change)) }
    Column(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(sideBars).verticalScroll(rememberScrollState()),
    ) {
        ThemeGroup(state.shownTheme, strings, choose)
        AppListRow(
            title = strings.language,
            line = state.shownLanguage.label(strings),
            onClick = { onIntent(AppearanceIntent.OpenLanguageSheet) },
        )
        DisplaySizeGroup(state.shownDisplaySize, strings, choose)
        MotionGroup(state.shownMotion, strings, choose)
    }
    if (state.languageSheetOpen) {
        LanguageSheet(state.shownLanguage, strings, choose) { onIntent(AppearanceIntent.CloseLanguageSheet) }
    }
}

@Composable
private fun ThemeGroup(shown: ThemeChoice, strings: SettingsStrings, choose: (SettingChange) -> Unit) {
    GroupHeading(strings.theme)
    AppRadioGroup {
        for (choice in ThemeChoice.entries) {
            AppRadioRow(
                label = choice.label(strings),
                selected = choice == shown,
                onClick = { choose(SettingChange.Theme(choice)) },
                helper = if (choice == ThemeChoice.System) strings.followsDevice else null,
            )
        }
    }
}

@Composable
private fun DisplaySizeGroup(shown: DisplaySizeChoice, strings: SettingsStrings, choose: (SettingChange) -> Unit) {
    GroupHeading(strings.displaySize)
    AppRadioGroup {
        for (choice in DisplaySizeChoice.entries) {
            AppRadioRow(
                label = choice.label(strings),
                selected = choice == shown,
                onClick = { choose(SettingChange.DisplaySize(choice)) },
                helper = if (choice == DisplaySizeChoice.Automatic) strings.displaySizeAutomaticLine else null,
            )
        }
    }
}

@Composable
private fun MotionGroup(shown: MotionChoice, strings: SettingsStrings, choose: (SettingChange) -> Unit) {
    Column {
        GroupHeading(strings.motion)
        AppRadioGroup {
            for (choice in MotionChoice.entries) {
                AppRadioRow(
                    label = choice.label(strings),
                    selected = choice == shown,
                    onClick = { choose(SettingChange.Motion(choice)) },
                    helper = if (choice == MotionChoice.System) strings.followsDevice else null,
                )
            }
        }
        AppText(
            text = strings.motionHelper,
            modifier = Modifier.padding(horizontal = AppTheme.spacing.x4, vertical = AppTheme.spacing.x2),
            style = AppTheme.typography.bodySmall,
            color = AppTheme.colors.onSurfaceVariant,
        )
    }
}

/** The language's sheet: System default, then each language by its own name (SPEC; ADR 0012). */
@Composable
private fun LanguageSheet(
    shown: LanguageChoice,
    strings: SettingsStrings,
    choose: (SettingChange) -> Unit,
    onClose: () -> Unit,
) {
    AppBottomSheet(title = strings.language, closeLabel = strings.close, onDismissRequest = onClose) {
        AppRadioGroup {
            for (choice in LanguageChoice.entries) {
                AppRadioRow(
                    label = choice.label(strings),
                    selected = choice == shown,
                    onClick = { choose(SettingChange.Language(choice)) },
                )
            }
        }
    }
}

/** A group's heading in `titleSmall` and `onSurfaceVariant`, a heading for screen readers (F1). */
@Composable
private fun GroupHeading(text: String) {
    AppText(
        text = text,
        modifier = Modifier
            .padding(start = AppTheme.spacing.x4, end = AppTheme.spacing.x4, top = AppTheme.spacing.x4)
            .semantics { heading() },
        style = AppTheme.typography.titleSmall,
        color = AppTheme.colors.onSurfaceVariant,
    )
}

@Preview
@Composable
private fun AppearanceScreenPreview(
    @PreviewParameter(AppearancePreviewProvider::class) preview: ThemedPreviewParameter<AppearanceState>,
) {
    AppPreview(preview.config) {
        AppearanceScreen(state = preview.value, onIntent = {})
    }
}
