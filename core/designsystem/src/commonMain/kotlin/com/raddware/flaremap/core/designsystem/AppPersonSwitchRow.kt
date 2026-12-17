package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** The ring around the active person's avatar, and the gap between it and the avatar (app-shell hand-off; S730). */
internal val PersonRingWidth = 3.dp
internal val PersonRingGap = 1.dp

/** The status dot's size, as a chip's dot (`DESIGN_SYSTEM.md` section 11, the Chip row). */
internal val StatusDotSize = 8.dp

/** The active row's tint: `onSurface` at this opacity (owner, 2026-12-17, S722). */
internal const val ACTIVE_ROW_TINT_ALPHA = 0.04f

internal const val PERSON_RING_TAG = "AppPersonSwitchRow.ring"
internal const val STATUS_DOT_TAG = "AppPersonSwitchRow.dot"
internal const val ACTIVE_CHECK_TAG = "AppPersonSwitchRow.check"

/** Whether a person has logged anything today (design review 03-b6: at least one entry dated today). */
public enum class AppPersonToday { Logged, NotYet }

/** A person's status in the switcher: [today] draws the dot, [label] says it in the user's language. */
@Immutable
public class AppPersonStatus(public val today: AppPersonToday, public val label: String)

/**
 * A row of the person switcher (`DESIGN_SYSTEM.md` section 11, the Person switcher row; app-shell hand-off; owner,
 * 2026-12-17, S730): the [identity]'s avatar, its name in `titleMedium`, and under it the [status] as a dot with its
 * label, a `primary` dot for [AppPersonToday.Logged] and an `outline` dot for [AppPersonToday.NotYet] (03-b6). The
 * [active] person's avatar has a 3dp `primary` ring, the row ends with `ic_check` and is tinted 4% `onSurface` (S722);
 * the ring and the check keep the state from being colour alone (A11Y-04). With no [status], when the person's day did
 * not load, the row has no dot and no label, so a failure never reads as "not yet" (owner, 2026-12-17, S673).
 *
 * The whole row is one button read as the name, then the status, then "selected" on the active row, for example
 * "Sam, Logged today, selected" (A11Y-03); the avatar, the ring, the dot and the check only decorate. The avatar is
 * the list row's, 40dp (28dp at Compact density, owner, 2026-12-10), and keeps its size at 200% text, while the row
 * grows (UI-15). Sizes, padding and corners are the list row's, two lines high: 64dp, and 52dp at Compact density.
 * Built on Material's `ListItem` (UI-17).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppPersonSwitchRow(
    identity: AppIdentity,
    status: AppPersonStatus?,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    // Two lines high even with no status, so the people's rows are one height.
    val sizes = rowSizes(hasLine = true)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.extraLargeIncreased
    ListItem(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .focusRing(visible = focused, shape = shape, color = colors.onSurface)
            .heightIn(min = sizes.minHeight)
            .semantics {
                role = Role.Button
                if (active) selected = true
            },
        leadingContent = {
            Box(Modifier.padding(end = sizes.besideGap)) { RingedAvatar(identity, active) }
        },
        trailingContent = if (active) {
            {
                AppIcon(
                    AppIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.padding(start = sizes.besideGap).testTag(ACTIVE_CHECK_TAG),
                    tint = colors.primary,
                )
            }
        } else {
            null
        },
        supportingContent = status?.let { shown -> { StatusLine(shown) } },
        verticalAlignment = Alignment.CenterVertically,
        shapes = ListItemDefaults.shapes(
            shape = shape,
            selectedShape = shape,
            pressedShape = shape,
            focusedShape = shape,
            hoveredShape = shape,
            draggedShape = shape,
        ),
        colors = ListItemDefaults.colors(
            containerColor = if (active) colors.onSurface.copy(alpha = ACTIVE_ROW_TINT_ALPHA) else Color.Transparent,
            contentColor = colors.onSurface,
            leadingContentColor = colors.onSurface,
            trailingContentColor = colors.primary,
            supportingContentColor = colors.onSurfaceVariant,
        ),
        contentPadding = sizes.padding,
        interactionSource = interaction,
    ) {
        AppText(text = identity.name, style = AppTheme.typography.titleMedium, color = colors.onSurface)
    }
}

/**
 * The avatar with room for the ring around it, so active and other rows line up. The ring is drawn only when
 * [active], along the avatar's own outline: [PersonRingGap] outside it and [PersonRingWidth] wide on every identity
 * shape, which a border of the shape scaled up would not be (the pill and the diamond are not as wide as their box).
 */
@Composable
private fun RingedAvatar(identity: AppIdentity, active: Boolean) {
    val avatar = if (AppTheme.density == AppDensity.Compact) CompactAvatarSize else AvatarSize
    val ring = if (active) {
        Modifier.testTag(PERSON_RING_TAG).outlineRing(identity.shape.outline(), AppTheme.colors.primary)
    } else {
        Modifier
    }
    Box(
        modifier = Modifier.size(avatar + (PersonRingWidth + PersonRingGap) * 2).then(ring),
        contentAlignment = Alignment.Center,
    ) {
        AvatarMark(identity)
    }
}

/**
 * A ring [PersonRingWidth] wide and [PersonRingGap] outside the outline of [shape] drawn at the size of this box less
 * the ring and the gap on each side: the outline stroked as wide as gap and ring on each side, outside the shape only,
 * with the gap cleared again. It needs its own layer for the clearing.
 */
private fun Modifier.outlineRing(shape: Shape, color: Color): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithCache {
        val reach = (PersonRingWidth + PersonRingGap).toPx()
        val inner = Size(size.width - reach * 2, size.height - reach * 2)
        val path = Path().apply {
            addOutline(shape.createOutline(inner, layoutDirection, this@drawWithCache))
            translate(Offset(reach, reach))
        }
        val ring = Stroke(width = reach * 2)
        val gap = Stroke(width = PersonRingGap.toPx() * 2)
        onDrawBehind {
            clipPath(path, ClipOp.Difference) {
                drawPath(path, color, style = ring)
                drawPath(path, color, style = gap, blendMode = BlendMode.Clear)
            }
        }
    }

/** The status dot, then its label in `bodyMedium` `onSurfaceVariant`. */
@Composable
private fun StatusLine(status: AppPersonStatus) {
    val colors = AppTheme.colors
    val dot = when (status.today) {
        AppPersonToday.Logged -> colors.primary
        AppPersonToday.NotYet -> colors.outline
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.testTag(STATUS_DOT_TAG).size(StatusDotSize).background(dot, AppTheme.shapes.full))
        AppText(text = status.label, style = AppTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
    }
}

/** The active person who has logged today, then one who has not. */
@Preview
@Composable
private fun AppPersonSwitchRowPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val accents = AppTheme.accents
        val first = AppIdentity(strings.sampleRowTitle, accents.blue, AppIdentityShape.Pill)
        val second = AppIdentity(strings.sampleRowTitleSecond, accents.rose, AppIdentityShape.Arch)
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.rowGap)) {
            AppPersonSwitchRow(
                first,
                AppPersonStatus(AppPersonToday.Logged, strings.sampleLoggedToday),
                active = true,
                onClick = {},
            )
            AppPersonSwitchRow(
                second,
                AppPersonStatus(AppPersonToday.NotYet, strings.sampleNotYetToday),
                active = false,
                onClick = {},
            )
        }
    }
}
