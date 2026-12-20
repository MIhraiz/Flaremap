package com.raddware.flaremap.feature.illnesses.impl.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppIconButton
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppListRow
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.AppUpdatingPill
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings

/**
 * "Add illness", the templates (illness profiles design, `HANDOFF.md` section 2; SPEC A2): a full screen whose top bar
 * is titled "Add illness" and ends in Close (`ic_close`; S741), then the phase through `ScreenStateLayout` (UI-06).
 * Content is one row per template with its metric names as the supporting line, then "Blank" (S742); a tap on a row
 * is the whole choice, so no row is "selected" and no action sits below. The screen's own failure is worded here
 * (UI-16): "Templates did not load" with "Try again", which sends `Retry`; a failure with no kind stays the default
 * slot's, each with "Blank" under it (S744, S750). Blank is always offered, so the screen has no empty state. The
 * refresh notice is a toast the entry sends, not drawn here (ADR 0010, decision 2).
 */
@Composable
internal fun TemplatesScreen(
    state: TemplatesState,
    onIntent: (TemplatesIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentIllnessesStrings()
    Column(modifier = modifier.fillMaxSize().padding(start = AppTheme.shellStartInset)) {
        AppTopBar(
            title = strings.addIllness,
            actions = {
                AppIconButton(
                    AppIcons.Close,
                    contentDescription = strings.close,
                    onClick = { onIntent(TemplatesIntent.Close) },
                )
            },
        )
        ScreenStateLayout(
            phase = state.phase,
            onRetry = { onIntent(TemplatesIntent.Retry) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            slots = ScreenStateSlots(error = templatesErrorSlot(onIntent)),
        ) { isRefreshing ->
            TemplatesContent(state, isRefreshing, onIntent)
        }
    }
}

/**
 * The templates' error slot (UI-16): its own failure with its own message and "Try again", and for a failure with no
 * kind the default slot's, each with "Blank" directly under it, because Blank needs no template (owner, 2026-12-18,
 * S744, for its own failure; the unknown failure too is the integrator's choice, S750). The block sits where
 * `ScreenStateLayout` centres every error, clear of the side and bottom system bars.
 * Moved here from the contract's commit with the screen, as the Settings screens did.
 */
private fun templatesErrorSlot(
    onIntent: (TemplatesIntent) -> Unit,
): @Composable (error: ScreenError, onRetry: () -> Unit) -> Unit {
    val failureSlot = specificErrorSlot<TemplatesFailure> { failure ->
        val strings = currentIllnessesStrings()
        when (failure) {
            TemplatesFailure.DidNotLoad -> ErrorState(
                message = strings.templatesDidNotLoad,
                action = ErrorStateAction(
                    strings.tryAgain,
                    onClick = { onIntent(TemplatesIntent.Retry) },
                    icon = AppIcons.Retry,
                ),
            )
        }
    }
    return { error, onRetry ->
        val insets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        Column(Modifier.windowInsetsPadding(insets)) {
            failureSlot(error, onRetry)
            AppListRow(
                title = currentIllnessesStrings().blank,
                onClick = { onIntent(TemplatesIntent.Blank) },
                modifier = Modifier.padding(horizontal = AppTheme.spacing.screenMargin.of(AppTheme.windowSize)),
            )
        }
    }
}

/**
 * The rows a row gap apart inside the screen margin, under the updating pill while a refresh runs. The list keeps
 * clear of the side system bars and scrolls above the bottom one, as the Illnesses list does.
 */
@Composable
private fun TemplatesContent(
    state: TemplatesState,
    isRefreshing: Boolean,
    onIntent: (TemplatesIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentIllnessesStrings()
    val spacing = AppTheme.spacing
    val margin = spacing.screenMargin.of(AppTheme.windowSize)
    val sideBars = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)
    val bottomBar = WindowInsets.systemBars.only(WindowInsetsSides.Bottom).asPaddingValues()
    Column(modifier = modifier.fillMaxSize().windowInsetsPadding(sideBars)) {
        if (isRefreshing) {
            AppUpdatingPill(
                label = strings.updating,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = spacing.blockGap),
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(
                start = margin,
                end = margin,
                bottom = bottomBar.calculateBottomPadding() + margin,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.rowGap),
        ) {
            items(state.templates, key = { it.key }) { template ->
                AppListRow(
                    title = template.name,
                    onClick = { onIntent(TemplatesIntent.Pick(template.key)) },
                    line = strings.metricNames(template.metricNames).takeIf { template.metricNames.isNotEmpty() },
                )
            }
            item(key = BLANK_KEY) {
                AppListRow(title = strings.blank, onClick = { onIntent(TemplatesIntent.Blank) })
            }
        }
    }
}

private const val BLANK_KEY = "blank"

@Preview
@Composable
private fun TemplatesScreenPreview(
    @PreviewParameter(TemplatesPreviewProvider::class) preview: ThemedPreviewParameter<TemplatesState>,
) {
    AppPreview(preview.config) {
        TemplatesScreen(state = preview.value, onIntent = {})
    }
}
