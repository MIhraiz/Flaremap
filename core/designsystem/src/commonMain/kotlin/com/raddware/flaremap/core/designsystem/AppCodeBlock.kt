package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_banner_line
import flaremap.core.designsystem.generated.resources.preview_trace
import org.jetbrains.compose.resources.stringResource

internal const val CODE_BLOCK_TEXT_TAG = "AppCodeBlock.text"

/** The block's cap: 12 lines of 16 and its 12dp padding, as the frames draw it (owner, 2026-12-05, `REVIEW.md` d31). */
private val CodeBlockMaxHeight = 208.dp

/**
 * Monospaced text such as a stack trace (proof slice design c12, `HANDOFF.md` section 2.5), built from Material's
 * `Surface` and `Text` (UI-17): the platform's monospace at 12 / 16 on `surfaceContainerHigh` with `small` corners and
 * 12dp padding. Lines never wrap; the block grows with [text] up to 208dp (d31) and scrolls both ways. It reads left
 * to right in either layout direction. It is a tab stop with the focus ring, named by [label] for screen readers;
 * from the keyboard Page Up and Page Down scroll it down and up, and only a pointer scrolls it sideways (owner,
 * 2026-12-05, `REVIEW.md` d32). At Compact density it also draws a 6dp `outline` scroll bar on the right and at the
 * bottom while its text overflows (owner, 2026-11-30, `REVIEW.md` a7; `HANDOFF-21.md` 3.5; d41): a thumb that shows
 * the place and takes no input ([scrollbars]).
 */
@Composable
public fun AppCodeBlock(text: String, label: String, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.small
    val across = rememberScrollState()
    val down = rememberScrollState()
    Surface(
        modifier = modifier.focusRing(visible = focused, shape = shape, color = AppTheme.colors.onSurface),
        shape = shape,
        color = AppTheme.colors.surfaceContainerHigh,
        contentColor = AppTheme.colors.onSurface,
    ) {
        // Inside the block only: the caller's modifier keeps the screen's direction.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                Modifier
                    .heightIn(max = CodeBlockMaxHeight)
                    // Over the whole viewport, outside the scrolling, so the thumb does not scroll with the text.
                    .scrollbars(
                        horizontal = across,
                        vertical = down,
                        color = AppTheme.colors.outline,
                        enabled = AppTheme.density == AppDensity.Compact,
                    ),
                // The surface's own minimum size reaches the scrolling box, as it did before the bars.
                propagateMinConstraints = true,
            ) {
                Box(
                    Modifier
                        // Unbounded across, so no line wraps.
                        .horizontalScroll(across)
                        // Innermost of the two, so Page Up and Page Down from the focused block scroll it down and up.
                        .verticalScroll(down)
                        .focusable(interactionSource = interaction)
                        .semantics { contentDescription = label }
                        .padding(AppTheme.spacing.x3),
                ) {
                    Text(
                        text = text,
                        modifier = Modifier.testTag(CODE_BLOCK_TEXT_TAG),
                        style = AppTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            textDirection = TextDirection.Ltr,
                        ),
                    )
                }
            }
        }
    }
}

/** The code block with a short line. */
@Preview
@Composable
private fun AppCodeBlockPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        AppCodeBlock(stringResource(Res.string.preview_banner_line), stringResource(Res.string.preview_trace))
    }
}
