package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_banner_dismiss
import flaremap.core.designsystem.generated.resources.preview_banner_line
import flaremap.core.designsystem.generated.resources.preview_banner_title
import flaremap.core.designsystem.generated.resources.preview_details
import org.jetbrains.compose.resources.stringResource

internal const val BANNER_ICON_TAG = "AppBanner.icon"
internal const val BANNER_TEXT_TAG = "AppBanner.text"

/** The banner's sizes for its host, which decides its width and place (`REVIEW.md` d20). */
public object AppBannerDefaults {
    /** The widest the host lets the banner grow (`DESIGN_SYSTEM.md` section 6.1; `HANDOFF.md` section 2.4). */
    public val MaxWidth: Dp = 560.dp
}

/** The banner's Dismiss button: the label screen readers read for it, and what it does. */
@Immutable
public class AppBannerDismiss(public val label: String, public val onClick: () -> Unit)

/**
 * A banner that something failed (`DESIGN_SYSTEM.md` section 11, failed-save banner; proof slice design c8,
 * `HANDOFF.md` section 2.4): an `errorContainer` card with `large` corners and no shadow, holding `ic_warning`, the
 * [title] in `titleMedium`, an optional [line] in `bodyMedium` that always reads left to right (an exception's name
 * and reason, for example), an optional [action] and the [dismiss] button with `ic_close`, all in `onErrorContainer`.
 * Long text wraps and is never cut (UI-15).
 *
 * On a compact window the action sits on a second row at the end; on wider windows everything is on one row,
 * centred. The banner is the card alone: where it sits, how wide it may grow and how it moves belong to its host.
 * It is a polite live region and takes no focus when it appears (A11Y-03). It is Material's `Surface` (UI-17): a tap
 * on it outside its buttons stays on it and reaches nothing behind (owner, 2026-12-05; `REVIEW.md` d36), and its node
 * is marked a container, which desktop screen readers still read as a label because it carries the banner's text.
 *
 * Sizes from the frames, the main session's calls of 2026-12-04 under the owner's "Follow the frames" (`REVIEW.md`
 * d14 to d20; Compact density, d41): padding 16 (12 at Compact), with Dismiss 8 in from the top and end edges; the
 * text 12 after the icon; the title's first line centred on Dismiss and the icon on that line; the line 4 under the
 * title; the second row 6 under the text.
 */
@Composable
public fun AppBanner(
    title: String,
    dismiss: AppBannerDismiss,
    modifier: Modifier = Modifier,
    line: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val parts = BannerParts(title, line, dismiss)
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        shape = AppTheme.shapes.large,
        color = AppTheme.colors.errorContainer,
        contentColor = AppTheme.colors.onErrorContainer,
    ) {
        if (AppTheme.windowSize == AppWindowSize.Compact) {
            TwoRowBanner(parts, action)
        } else {
            OneRowBanner(parts, action)
        }
    }
}

/** What every banner layout shows besides its action. */
private class BannerParts(val title: String, val line: String?, val dismiss: AppBannerDismiss)

/**
 * The banner's distances, which follow the density (`REVIEW.md` d41). The padding is the card padding (16, 12 at
 * Compact). Dismiss's circle sits 8dp from the top and end edges and the action 16dp (12 at Compact) from it at both
 * densities, but at Compact the circle is 36dp inside a 40dp target, so the layout, which places the target, takes
 * 2dp off each distance to the circle (`overhang`).
 */
private class BannerSizes(
    val padding: Dp,
    /** Between the banner's top and end edges and Dismiss's target. */
    val dismissInset: Dp,
    /** Between the icon and the text. */
    val iconGap: Dp,
    /** Before the action. */
    val beforeAction: Dp,
    /** Between the action and Dismiss's target. */
    val afterAction: Dp,
    /** Dismiss's target, which its room in the text row reserves. */
    val dismissTarget: Dp,
)

@Composable
private fun bannerSizes(): BannerSizes {
    val spacing = AppTheme.spacing
    val overhang = (spacing.minTouchTarget - AppTheme.density.iconButtonSize) / 2
    val actionGap = if (AppTheme.density == AppDensity.Compact) spacing.x3 else spacing.x4
    return BannerSizes(
        padding = spacing.cardPadding,
        dismissInset = spacing.x2 - overhang,
        iconGap = spacing.x3,
        beforeAction = actionGap,
        afterAction = actionGap - overhang,
        dismissTarget = spacing.minTouchTarget,
    )
}

/** Icon, text and Dismiss on the first row; the action, if any, on a second row at the end. */
@Composable
private fun TwoRowBanner(parts: BannerParts, action: (@Composable () -> Unit)?) {
    val spacing = AppTheme.spacing
    val sizes = bannerSizes()
    // The title's first line is centred on Dismiss, which sits x2 from the top; the icon is centred on that line.
    val firstLine = with(LocalDensity.current) { AppTheme.typography.titleMedium.lineHeight.toDp() }
    val textTop = ((sizes.dismissTarget - firstLine) / 2).coerceAtLeast(Dp(0f))
    // Dismiss is placed after the action, so the tab order is "Details", then Dismiss (HANDOFF.md, tab order).
    Box(
        Modifier.padding(
            start = sizes.padding,
            top = sizes.dismissInset,
            end = sizes.dismissInset,
            bottom = sizes.padding,
        ),
    ) {
        Column {
            Row {
                BannerIcon(Modifier.padding(top = textTop + (firstLine - AppIconSize.Default.current) / 2))
                Spacer(Modifier.width(sizes.iconGap))
                BannerText(parts, Modifier.weight(1f).padding(top = textTop))
                // Dismiss's room; Dismiss itself is placed last, over it.
                Spacer(Modifier.size(sizes.dismissTarget))
            }
            if (action != null) {
                Spacer(Modifier.height(spacing.x1Half))
                Box(
                    Modifier.fillMaxWidth().padding(end = sizes.padding - sizes.dismissInset),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    action()
                }
            }
        }
        AppIconButton(
            AppIcons.Close,
            contentDescription = parts.dismiss.label,
            onClick = parts.dismiss.onClick,
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }
}

/** Icon, text, the action and Dismiss on one row, each centred on it. */
@Composable
private fun OneRowBanner(parts: BannerParts, action: (@Composable () -> Unit)?) {
    val sizes = bannerSizes()
    Row(
        Modifier.padding(start = sizes.padding, end = sizes.dismissInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BannerIcon()
        Spacer(Modifier.width(sizes.iconGap))
        BannerText(parts, Modifier.weight(1f).padding(vertical = sizes.padding))
        BannerAction(action, sizes)
        AppIconButton(AppIcons.Close, contentDescription = parts.dismiss.label, onClick = parts.dismiss.onClick)
    }
}

/** The action with its gaps on each side, or nothing. */
@Composable
private fun RowScope.BannerAction(action: (@Composable () -> Unit)?, sizes: BannerSizes) {
    if (action != null) {
        Spacer(Modifier.width(sizes.beforeAction))
        Box(Modifier.align(Alignment.CenterVertically)) { action() }
        Spacer(Modifier.width(sizes.afterAction))
    }
}

/** `ic_warning`, which only decorates: the title says what happened. */
@Composable
private fun BannerIcon(modifier: Modifier = Modifier) {
    AppIcon(AppIcons.Warning, contentDescription = null, modifier = modifier.testTag(BANNER_ICON_TAG))
}

/** The title, then the line 4dp under it, always left to right. */
@Composable
private fun BannerText(parts: BannerParts, modifier: Modifier = Modifier) {
    // The line follows the title directly (d17).
    Column(modifier.testTag(BANNER_TEXT_TAG)) {
        AppText(text = parts.title, style = AppTheme.typography.titleMedium)
        if (parts.line != null) {
            AppText(text = parts.line, style = AppTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr))
        }
    }
}

/** The debug banner's words with its "Details" action, on a compact window and on a wider one. */
internal class BannerPreviewProvider : ThemedPreviewParameterProvider<AppWindowSize>() {
    override val parameters: Set<AppWindowSize> = setOf(AppWindowSize.Compact, AppWindowSize.Expanded)
}

@Preview
@Composable
private fun AppBannerPreview(
    @PreviewParameter(BannerPreviewProvider::class) parameter: ThemedPreviewParameter<AppWindowSize>,
) {
    AppPreview(parameter.config) {
        AppWindowSizeProvider(parameter.value) {
            AppBanner(
                title = stringResource(Res.string.preview_banner_title),
                dismiss = AppBannerDismiss(stringResource(Res.string.preview_banner_dismiss), onClick = {}),
                modifier = Modifier.padding(AppTheme.spacing.x4),
                line = stringResource(Res.string.preview_banner_line),
                action = { OnCardAppButton(stringResource(Res.string.preview_details), onClick = {}) },
            )
        }
    }
}
