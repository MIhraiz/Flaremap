package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

internal const val STATUS_ICON_TAG = "AppStatusCard.icon"
internal const val STATUS_ACTION_TAG = "AppStatusCard.action"

/** What a status card says happened, which picks its colours and icon. */
public enum class AppStatusKind {
    /** It worked, such as "Copy saved": `primaryContainer` with `ic_check`. */
    Success,

    /** It failed, such as "Couldn't save the copy": `errorContainer` with `ic_warning`. */
    Failure,

    /** Nothing failed and nothing was done, such as "Not built yet": `surfaceContainerHigh` with `ic_info`. */
    Info,
}

/** A status card's words: the [title], what happened, and the [line] under it. */
@Immutable
public data class AppStatus(val kind: AppStatusKind, val title: String, val line: String)

/** A status card's one action, such as "Try again", and what it does. */
@Immutable
public class AppStatusAction(public val label: String, public val onClick: () -> Unit)

/**
 * The result of an action shown on a screen that has no toasts, such as the start error's "Copy saved" (start-error
 * draft, sections 6, 7 and 9; owner, 2026-12-21, answer 6): the failed-save banner's shape (`DESIGN_SYSTEM.md` section
 * 11) in the colours of the [status]'s kind. It is Material's `Surface` (UI-17) with `large` corners and no shadow,
 * holding the kind's icon, the title in `titleMedium` and the line in `bodyMedium` under it, both in the kind's
 * on-colour and in the language's direction. An optional [action] sits under the text as Material's `TextButton`, its
 * label underlined in the on-colour and lined up with the text; an optional [dismiss] button with `ic_close` sits in
 * the top end corner. Long text wraps and is never cut (UI-15). The card is as wide as its host makes it.
 *
 * It is marked a polite live region that takes no focus when it appears, with the title and the line merged into one
 * node (A11Y-03); whether a screen reader announces a new or changed result once has not been heard (`UNVERIFIED.md`).
 * Colour is never the only sign: each kind has its icon and its words (A11Y-04).
 *
 * Sizes from the draft: padding 16 (12 at Compact), the text 12 after the icon, the action 4 under the line, and
 * Dismiss's touch target half the padding in from the top and end edges. The draft puts the target flush with the top
 * edge; there the card, which clips to its corners, would cut Dismiss's focus ring (S1094).
 */
@Composable
public fun AppStatusCard(
    status: AppStatus,
    modifier: Modifier = Modifier,
    action: AppStatusAction? = null,
    dismiss: AppBannerDismiss? = null,
) {
    val colors = AppTheme.colors
    val (container, content) = when (status.kind) {
        AppStatusKind.Success -> colors.primaryContainer to colors.onPrimaryContainer
        AppStatusKind.Failure -> colors.errorContainer to colors.onErrorContainer
        AppStatusKind.Info -> colors.surfaceContainerHigh to colors.onSurface
    }
    val spacing = AppTheme.spacing
    val padding = spacing.cardPadding
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        shape = AppTheme.shapes.large,
        color = container,
        contentColor = content,
    ) {
        Box {
            Row(Modifier.padding(padding)) {
                AppIcon(status.kind.icon, contentDescription = null, modifier = Modifier.testTag(STATUS_ICON_TAG))
                Spacer(Modifier.width(spacing.x3))
                Column(Modifier.weight(1f)) {
                    AppText(text = status.title, style = AppTheme.typography.titleMedium)
                    AppText(text = status.line, style = AppTheme.typography.bodyMedium)
                    if (action != null) {
                        Spacer(Modifier.height(spacing.x1))
                        StatusAction(action, content)
                    }
                }
                if (dismiss != null) {
                    // Dismiss's room: the gap before it and its target, less what it reaches into the padding.
                    Spacer(Modifier.width(spacing.x3 + spacing.minTouchTarget - padding / 2))
                }
            }
            if (dismiss != null) {
                AppIconButton(
                    AppIcons.Close,
                    contentDescription = dismiss.label,
                    onClick = dismiss.onClick,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = padding / 2, end = padding / 2),
                )
            }
        }
    }
}

/** The kind's icon, which only decorates: the title says what happened. */
internal val AppStatusKind.icon: AppIconSource
    get() = when (this) {
        AppStatusKind.Success -> AppIcons.Check
        AppStatusKind.Failure -> AppIcons.Warning
        AppStatusKind.Info -> AppIcons.Info
    }

/**
 * The action: Material's `TextButton` in the card's on-colour with its label underlined, at least the touch target
 * high, with the focus ring on keyboard focus. It is moved back by Material's start padding, so its label, not its
 * touch target, lines up with the text above it, as drawn.
 */
@Composable
private fun StatusAction(action: AppStatusAction, color: Color) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.full
    val padding = ButtonDefaults.TextButtonContentPadding
    TextButton(
        onClick = action.onClick,
        modifier = Modifier
            .offset(x = -padding.calculateStartPadding(LocalLayoutDirection.current))
            .testTag(STATUS_ACTION_TAG)
            .focusRing(visible = focused, shape = shape, color = AppTheme.colors.onSurface)
            .heightIn(min = AppTheme.spacing.minTouchTarget),
        shape = shape,
        colors = ButtonDefaults.textButtonColors(contentColor = color),
        contentPadding = padding,
        interactionSource = interaction,
    ) {
        AppText(
            text = action.label,
            style = AppTheme.typography.labelLarge.copy(textDecoration = TextDecoration.Underline),
        )
    }
}

/** A failure with its action and Dismiss, a success and a note with Dismiss, and a failure with neither. */
@Preview
@Composable
private fun AppStatusCardPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val dismiss = AppBannerDismiss(strings.sampleBannerDismiss, onClick = {})
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            AppStatusCard(
                AppStatus(AppStatusKind.Failure, strings.sampleCopyFailed, strings.sampleRowLine),
                action = AppStatusAction(strings.sampleAction, onClick = {}),
                dismiss = dismiss,
            )
            AppStatusCard(
                AppStatus(AppStatusKind.Success, strings.sampleCopied, strings.sampleRowLine),
                dismiss = dismiss,
            )
            AppStatusCard(
                AppStatus(AppStatusKind.Info, strings.sampleRowTitle, strings.sampleRowLine),
                dismiss = dismiss,
            )
            AppStatusCard(AppStatus(AppStatusKind.Failure, strings.sampleCopyFailed, strings.sampleRowLine))
        }
    }
}
