package com.raddware.flaremap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.designsystem.AppIcon
import com.raddware.flaremap.core.designsystem.AppIconSize
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import com.raddware.flaremap.core.designsystem.DestructiveAppTextButton
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter

/**
 * Shown in place of the app while the data cannot be opened (start-error draft, 2026-12-22; ADR 0014, decision 1; ADR
 * 0015): why, what to do, and the buttons its cause offers, never onboarding, which would look like lost data. It
 * leaves by itself once an attempt works. It has no shell and no toasts (S1004, S1005), so each result is a card under
 * the actions. That card is outside the scroll and the content begins at a fixed distance from the top, so a card that
 * comes moves nothing under the finger.
 */
@Composable
internal fun StartErrorScreen(
    state: StartErrorState,
    onIntent: (StartErrorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val margin = AppTheme.screenMargin
    AppScaffold(modifier) { padding ->
        Column(Modifier.fillMaxSize().padding(padding), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter,
            ) {
                state.cause?.let { StartErrorContent(it, state, onIntent) }
            }
            state.notice?.let {
                StartErrorCard(
                    notice = it,
                    onTryAgain = { onIntent(StartErrorIntent.SaveCopy) }.takeIf { state.canSaveCopy },
                    onDismiss = { onIntent(StartErrorIntent.DismissNotice) },
                    modifier = Modifier
                        .padding(start = margin, end = margin, bottom = margin)
                        .widthIn(max = columnMaxWidth)
                        .fillMaxWidth(),
                )
            }
        }
    }
    state.question?.let { StartFreshDialog(it, state, onIntent) }
    state.report?.let { StartErrorReportModal(it, onIntent) }
}

/** The column, the card included, is at most as wide as a dialog, 480dp, on a wide window. */
private val columnMaxWidth: Dp
    @Composable @ReadOnlyComposable
    get() = AppTheme.spacing.x12 * 10

/** From the top of the window to the icon: 64dp on a phone, 120dp on a wider window. */
private val topMargin: Dp
    @Composable @ReadOnlyComposable
    get() = with(AppTheme.spacing) {
        if (AppTheme.windowSize == AppWindowSize.Compact) x12 + x4 else x12 * 2 + x6
    }

@Composable
private fun StartErrorContent(cause: StorageCause, state: StartErrorState, onIntent: (StartErrorIntent) -> Unit) {
    val spacing = AppTheme.spacing
    val margin = AppTheme.screenMargin
    val words = LocalAppStrings.current.shell.startError.words(cause)
    Column(
        modifier = Modifier
            .padding(start = margin, top = topMargin, end = margin, bottom = margin)
            .widthIn(max = columnMaxWidth)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.textGap),
    ) {
        AppIcon(
            icon = AppIcons.Warning,
            contentDescription = null,
            tint = AppTheme.colors.onSurfaceVariant,
            size = AppIconSize.Large,
        )
        AppText(
            text = words.title,
            modifier = Modifier.padding(top = spacing.x3 - spacing.textGap).semantics { heading() },
            style = AppTheme.typography.titleMedium.centred(),
        )
        QuietText(words.what, AppTheme.typography.bodyMedium)
        QuietText(words.advice, AppTheme.typography.bodyMedium)
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = spacing.x6 - spacing.textGap),
            verticalArrangement = Arrangement.spacedBy(spacing.x2),
        ) {
            state.buttons.forEachIndexed { index, button ->
                StartErrorAction(button, isMain = index == 0, isRunning = state.isRunning(button), onIntent = onIntent)
            }
        }
        if (state.offersStartFresh) StartFreshAction(state.canStartFresh, onIntent)
    }
}

/** "Start fresh" apart from the other buttons and quieter, so it is not tapped by mistake. */
@Composable
private fun StartFreshAction(isOn: Boolean, onIntent: (StartErrorIntent) -> Unit) {
    val texts = LocalAppStrings.current.shell.startError
    val spacing = AppTheme.spacing
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = spacing.x8 - spacing.textGap),
        verticalArrangement = Arrangement.spacedBy(spacing.x1 / 2),
    ) {
        DestructiveAppTextButton(
            text = texts.startFreshLabel,
            onClick = { onIntent(StartErrorIntent.OpenQuestion) },
            modifier = Modifier.fillMaxWidth(),
            enabled = isOn,
            leadingIcon = AppIcons.Delete,
        )
        QuietText(texts.startFreshHint, AppTheme.typography.bodySmall)
    }
}

@Composable
private fun QuietText(text: String, style: TextStyle) {
    AppText(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = style.centred(),
        color = AppTheme.colors.onSurfaceVariant,
    )
}

private fun TextStyle.centred(): TextStyle = copy(textAlign = TextAlign.Center)

@Preview
@Composable
private fun StartErrorScreenPreview(
    @PreviewParameter(StartErrorPreviewProvider::class) preview: ThemedPreviewParameter<StartErrorState>,
) {
    AppPreview(preview.config) {
        ProvideAppStrings(LocalAppLanguage.current) { StartErrorScreen(preview.value, onIntent = {}) }
    }
}
