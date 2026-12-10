package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SingleChoiceSegmentedButtonRowScope
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_nav_illnesses
import flaremap.core.designsystem.generated.resources.preview_nav_insights
import flaremap.core.designsystem.generated.resources.preview_nav_today
import org.jetbrains.compose.resources.stringResource

/** Test tag on a selected segment's check. */
internal const val SEGMENT_CHECK_TAG = "segment-check"

/** A segment's minimum height at Default density, and at Compact (`DESIGN_SYSTEM.md` sections 6 and 6.1). */
internal val SegmentHeight = 48.dp
internal val CompactSegmentHeight = 32.dp

/**
 * Segmented tabs (`DESIGN_SYSTEM.md` section 11): one choice of [labels], the one at [selectedIndex], as Material's
 * single-choice segmented button row (UI-17), a connected group with `full` outer corners and a 1dp `outline`
 * border. Each segment is at least 48dp high (32dp at Compact density, section 6.1), shares the width equally and
 * grows with its text (UI-15); its label is in `labelMedium`. The selected segment is `primaryContainer` with
 * `ic_check` at 18dp in `onPrimaryContainer`, so the choice is never colour alone (A11Y-04); unselected segments show
 * the surface beneath them (S115). Material brings the check in, scaling and fading, and with reduced motion its
 * scale snaps, as does the label's slide aside; a change of that setting reaches segments already shown.
 *
 * Screen readers read a group of radio buttons, each named by its label with its selected state (A11Y-03). Choosing
 * a segment calls [onSelect] with its index; the caller keeps the selection. Segments run from the start edge, so
 * they reverse in right-to-left layouts (UI-05). The row holds the touch target, at least the theme's minimum (40dp
 * at Compact density; A11Y-01), and the segments inside it are given none, so a 32dp segment keeps its size and the
 * focus ring drawn around the focused segment follows it, as the chip's does.
 */
@Composable
public fun AppSegmentedTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    // A minimum height is a minimum constraint, which Material's own 40dp minimum gives way to.
    val height = if (AppTheme.density == AppDensity.Compact) CompactSegmentHeight else SegmentHeight
    SingleChoiceSegmentedButtonRow(modifier.minimumInteractiveComponentSize().heightIn(min = height)) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
            // Material's segment remembers its label's spring when first composed, so a change of the reduced-motion
            // setting composes the segments afresh to reach it (A11Y-06).
            key(AppTheme.motion.isReduced) {
                labels.forEachIndexed { index, label ->
                    Segment(
                        label = label,
                        position = SegmentPosition(index, labels.size),
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        enabled = enabled,
                    )
                }
            }
        }
    }
}

/** Where a segment sits in its row, which gives its corners. */
private class SegmentPosition(val index: Int, val count: Int)

@Composable
private fun SingleChoiceSegmentedButtonRowScope.Segment(
    label: String,
    position: SegmentPosition,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean,
) {
    val colors = AppTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = SegmentedButtonDefaults.itemShape(position.index, position.count, AppTheme.shapes.full)
    SegmentedButton(
        selected = selected,
        onClick = onClick,
        shape = shape,
        modifier = Modifier
            .focusRing(visible = focused, shape = shape, color = colors.onSurface)
            .heightIn(min = if (AppTheme.density == AppDensity.Compact) CompactSegmentHeight else SegmentHeight),
        enabled = enabled,
        colors = SegmentedButtonDefaults.colors(
            activeContainerColor = colors.primaryContainer,
            activeContentColor = colors.onPrimaryContainer,
            activeBorderColor = colors.outline,
            inactiveContainerColor = Color.Transparent,
            inactiveContentColor = colors.onSurface,
            inactiveBorderColor = colors.outline,
        ),
        interactionSource = interaction,
        icon = {
            // Named: a trailing lambda would be the content of an unselected segment.
            SegmentedButtonDefaults.Icon(
                active = selected,
                activeContent = {
                    AppIcon(
                        icon = AppIcons.Check,
                        contentDescription = null,
                        modifier = Modifier.testTag(SEGMENT_CHECK_TAG),
                        size = AppIconSize.Small,
                    )
                },
            )
        },
    ) {
        AppText(text = label, style = AppTheme.typography.labelMedium.copy(textAlign = TextAlign.Center))
    }
}

/** Tabs with the first, then the last segment selected, a full-width row and a disabled one. */
@Preview
@Composable
private fun AppSegmentedTabsPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val labels = listOf(
            stringResource(Res.string.preview_nav_today),
            stringResource(Res.string.preview_nav_illnesses),
            stringResource(Res.string.preview_nav_insights),
        )
        Column {
            AppSegmentedTabs(labels, selectedIndex = 0, onSelect = {})
            AppSegmentedTabs(labels, selectedIndex = 2, onSelect = {}, modifier = Modifier.fillMaxWidth())
            AppSegmentedTabs(labels, selectedIndex = 1, onSelect = {}, enabled = false)
        }
    }
}
