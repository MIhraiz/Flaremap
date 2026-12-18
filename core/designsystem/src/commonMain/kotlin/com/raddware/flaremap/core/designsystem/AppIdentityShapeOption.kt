package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** Test tag on a shape option's tile. */
internal const val SHAPE_OPTION_TILE_TAG = "AppIdentityShapeOption.tile"

/** A shape option's tile at Default and at Compact density (F11 hand-off 3.11); its avatar keeps its own size. */
internal val ShapeOptionTileSize = 56.dp
internal val CompactShapeOptionTileSize = 40.dp

/** The chosen tile's ring in `primary`: the design system's selected ring, not the drawn outline and badge (S545). */
internal val ShapeOptionRingWidth = 3.dp

/**
 * One identity shape of the picker (F11; owner, 2026-12-13, S545): a 56dp tile (40dp at Compact density) with `large`
 * corners on Material's `Surface` (UI-17), holding the [identity] as an avatar in its shape, with the shape's [label]
 * under it. The chosen tile has a 3dp `primary` ring and its label in bold, so the choice is never colour alone
 * (A11Y-04); the ring replaces the drawn 2dp outline and check badge.
 *
 * The whole option, tile and label, is the control: screen readers read a radio button named [label] with its selected
 * state (A11Y-03). Put the options of one choice in [AppRadioGroup], so they are read as a group. Choosing one calls
 * [onClick]; the caller keeps the choice. Pressing and hovering show Material's indication (UI-17). The label wraps
 * and the option grows with it at 200% text (UI-15). Keyboard focus draws the focus ring around the tile.
 *
 * With no [onClick] (an archived illness's shape), the option is disabled: it ignores taps and focus, screen readers
 * read it as disabled with its selected state, and the whole option fades to Material's disabled opacity in its own
 * colours, so the chosen ring still shows (illness profiles design, deviation 3).
 */
@Composable
public fun AppIdentityShapeOption(
    identity: AppIdentity,
    label: String,
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val compact = AppTheme.density == AppDensity.Compact
    val tile = if (compact) CompactShapeOptionTileSize else ShapeOptionTileSize
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.large
    Column(
        modifier = modifier
            .widthIn(min = AppTheme.spacing.minTouchTarget)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                enabled = onClick != null,
                role = Role.RadioButton,
                onClick = { onClick?.invoke() },
            )
            .alpha(if (onClick == null) DISABLED_ALPHA else 1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1),
    ) {
        Surface(
            modifier = Modifier
                .testTag(SHAPE_OPTION_TILE_TAG)
                .focusRing(visible = focused, shape = shape, color = colors.onSurface)
                .size(tile),
            shape = shape,
            color = colors.surfaceContainerHigh,
            border = if (selected) BorderStroke(ShapeOptionRingWidth, colors.primary) else null,
        ) {
            Box(contentAlignment = Alignment.Center) { AppAvatar(identity) }
        }
        AppText(
            text = label,
            style = AppTheme.typography.labelMedium.copy(
                textAlign = TextAlign.Center,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            ),
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
        )
    }
}

/** The four shapes in one accent, the first chosen, enabled and then disabled. */
@Preview
@Composable
private fun AppIdentityShapeOptionPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val accent = AppTheme.accents.rose
        val shapes = AppIdentityShape.entries
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            for (enabled in listOf(true, false)) {
                AppRadioGroup {
                    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
                        shapes.forEachIndexed { index, shape ->
                            AppIdentityShapeOption(
                                identity = AppIdentity(strings.sampleValue, accent, shape),
                                label = strings.sampleRowTitle,
                                selected = index == 0,
                                onClick = if (enabled) ({}) else null,
                            )
                        }
                    }
                }
            }
        }
    }
}
