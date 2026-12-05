package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_copied
import flaremap.core.designsystem.generated.resources.preview_copy
import flaremap.core.designsystem.generated.resources.preview_copy_failed
import org.jetbrains.compose.resources.stringResource

/** "Copy" at Default density: the sheet action height and a minimum width (`HANDOFF-21.md` section 3.5). */
private val CopyHeight = 56.dp
private val CopyMinWidth = 96.dp

/** "Copy" at Compact density (`DESIGN_SYSTEM.md` section 6.1, the "Copy" row). */
private val CompactCopyHeight = 40.dp
private val CompactCopyMinWidth = 84.dp

/** What the copy button says in each [AppCopyState]; the caller gives the words in the user's language. */
@Immutable
public class AppCopyButtonLabels(public val copy: String, public val copied: String, public val failed: String) {
    internal fun of(state: AppCopyState): String = when (state) {
        AppCopyState.Ready -> copy
        AppCopyState.Copied -> copied
        AppCopyState.Failed -> failed
    }
}

/** Where a copy stands: ready to copy, just copied, or just failed. The caller times how long each shows. */
public enum class AppCopyState { Ready, Copied, Failed }

/**
 * The crash record's "Copy" (`HANDOFF-21.md` section 3.5; `DESIGN_SYSTEM.md` section 6.1, the "Copy" row; owner,
 * 2026-12-05, for the failed label): Material's tonal button (UI-17) on `surfaceContainerHigh` with `full` corners and
 * the [labels] text for [state] in `labelLarge` `onSurface`. It is 56dp high and at least 96dp wide, or 40 and 84 at
 * Compact density, and growing with its text (UI-15). It is as wide as its widest label, so changing [state] never
 * resizes it, in any language. One button read as its current label, and a polite live region, so "Copied" or the
 * failure is read when it appears (A11Y-03). Keyboard focus draws the focus ring (section 12).
 */
@Composable
public fun AppCopyButton(
    labels: AppCopyButtonLabels,
    state: AppCopyState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val compact = AppTheme.density == AppDensity.Compact
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.full
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .focusRing(visible = focused, shape = shape, color = AppTheme.colors.onSurface)
            .heightIn(min = if (compact) CompactCopyHeight else CopyHeight)
            .widthIn(min = if (compact) CompactCopyMinWidth else CopyMinWidth)
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = shape,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = AppTheme.colors.surfaceContainerHigh,
            contentColor = AppTheme.colors.onSurface,
        ),
        contentPadding = copyPadding(compact),
        interactionSource = interaction,
    ) {
        // Every label is laid out, so the button takes the widest; only the current one is seen and read.
        Box(contentAlignment = Alignment.Center) {
            for (shown in AppCopyState.entries) {
                val current = shown == state
                AppText(
                    text = labels.of(shown),
                    modifier = if (current) Modifier else Modifier.alpha(0f).clearAndSetSemantics {},
                    style = AppTheme.typography.labelLarge.copy(textAlign = TextAlign.Center),
                )
            }
        }
    }
}

/** A button's side padding at each density (section 6.1), with Material's 8dp above and below. */
@Composable
@ReadOnlyComposable
private fun copyPadding(compact: Boolean): PaddingValues {
    val side: Dp = if (compact) AppTheme.spacing.x4 else AppTheme.spacing.x6
    return PaddingValues(horizontal = side, vertical = AppTheme.spacing.x2)
}

/** The three labels in every preview variant. */
@Preview
@Composable
private fun AppCopyButtonPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val labels = AppCopyButtonLabels(
            copy = stringResource(Res.string.preview_copy),
            copied = stringResource(Res.string.preview_copied),
            failed = stringResource(Res.string.preview_copy_failed),
        )
        Column {
            for (state in AppCopyState.entries) {
                AppCopyButton(labels, state, onClick = {})
            }
        }
    }
}
