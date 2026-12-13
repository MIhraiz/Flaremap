package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.pill

/** Test tag on an avatar's shape. */
internal const val AVATAR_TAG = "AppAvatar"

/** An avatar's size at Default and at Compact density (`DESIGN_SYSTEM.md` section 6.1; owner, 2026-12-10). */
internal val AvatarSize = 40.dp
internal val CompactAvatarSize = 28.dp

/** The width of an avatar's outline in its accent (owner, 2026-12-13, S535). */
internal val AvatarOutlineWidth = 1.5.dp

/** The upright pill's width as a share of its height (S144). */
internal const val PILL_WIDTH = 0.6f

/**
 * The upright pill, from the shapes library Material's own shapes are made with (UI-17). `MaterialShapes.Pill` lies
 * on the diagonal and its start angle does not stand it up (S144).
 */
private val UprightPill: RoundedPolygon by lazy { RoundedPolygon.pill(width = PILL_WIDTH, height = 1f).normalized() }

/** The diamond's tips reach 0.5 plus 0.4142 times [DIAMOND_ROUNDING] in the unit box (F11 hand-off 3.11). */
private const val DIAMOND_RADIUS = 0.558f

/** The diamond's corner rounding, as a share of its box (F11 hand-off 3.11). */
private const val DIAMOND_ROUNDING = 0.14f

/**
 * A square standing on its corner with soft tips, filling the box. With four vertices the first one is at 0 degrees,
 * so the polygon needs no rotation. It is symmetric left to right and top to bottom, so it never mirrors.
 */
private val Diamond: RoundedPolygon by lazy {
    RoundedPolygon(
        numVertices = 4,
        radius = DIAMOND_RADIUS,
        centerX = 0.5f,
        centerY = 0.5f,
        rounding = CornerRounding(DIAMOND_ROUNDING),
    ).normalized()
}

/**
 * An illness's or a person's identity shape (`DESIGN_SYSTEM.md` section 5.3; owner, 2026-12-10, "Three now", and
 * 2026-12-13, S534): Material's rounded square and arch (round top, flat base), an upright pill (S144) and a diamond.
 * None is a circle, which is severity band 1. The outlines await the owner's approval in the avatar preview (UI-13;
 * `UNVERIFIED.md`).
 */
public enum class AppIdentityShape { Square, Arch, Pill, Diamond }

/** Who or what an avatar stands for: [name], whose first letter it shows, in [accent] and [shape]. */
@Immutable
public data class AppIdentity(val name: String, val accent: AccentColors, val shape: AppIdentityShape)

/** The Material 3 shape of this identity shape (UI-17). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AppIdentityShape.outline(): Shape = when (this) {
    AppIdentityShape.Square -> MaterialShapes.Square.toShape()
    AppIdentityShape.Arch -> MaterialShapes.Arch.toShape()
    AppIdentityShape.Pill -> UprightPill.toShape()
    AppIdentityShape.Diamond -> Diamond.toShape()
}

/**
 * A person's or an illness's mark (`DESIGN_SYSTEM.md` section 11; owner, 2026-12-10, "Shape + initial"): the
 * [identity]'s shape filled with its accent `container`, with the first letter of its name in `titleMedium` and the
 * accent's `onContainer`, 40dp (28dp at Compact density). Like an icon it keeps its size at 200% text (UI-15). It
 * only decorates, because the name always stands beside it, so screen readers skip it; [AppAvatarButton] is the one
 * that is read.
 */
@Composable
@NonRestartableComposable
public fun AppAvatar(identity: AppIdentity, modifier: Modifier = Modifier) {
    AvatarMark(identity, modifier)
}

/**
 * [AppAvatar] as a button, such as the one that opens the person switcher (`DESIGN_SYSTEM.md` section 6.1): the 40dp
 * avatar in a 48dp target, or 28dp in a 36dp button with the 40dp target at Compact density (S143). Screen readers read
 * one button named [contentDescription], which the caller words (A11Y-03), and it is the tooltip at Compact density
 * as on [AppIconButton]. It is Material's `IconButton` (UI-17); keyboard focus draws the focus ring.
 */
@Composable
public fun AppAvatarButton(
    identity: AppIdentity,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val button: @Composable (Modifier, Dp) -> Unit = { buttonModifier, size ->
        IconButton(
            onClick = onClick,
            modifier = buttonModifier
                .focusRing(visible = focused, shape = AppTheme.shapes.full, color = AppTheme.colors.onSurface)
                // Material's own target and size come after this one and give way to it.
                .size(size)
                .semantics { this.contentDescription = contentDescription },
            interactionSource = interaction,
            shape = AppTheme.shapes.full,
        ) {
            AppAvatar(identity)
        }
    }
    if (AppTheme.density == AppDensity.Compact) {
        Box(modifier.minimumInteractiveComponentSize(), contentAlignment = Alignment.Center) {
            AppTooltip(text = contentDescription) { button(Modifier, AppDensity.Compact.iconButtonSize) }
        }
    } else {
        button(modifier, AppDensity.Default.iconButtonSize)
    }
}

/**
 * The mark itself, on Material's `Surface` (UI-17): the first letter of the [identity]'s name centred in its accent's
 * `onContainer` on its `container`, in its shape, outlined 1.5dp in the accent's `color` when [outlined], so it holds
 * against the light theme's surface (owner, 2026-12-13, S535), tagged [tag] for tests. Also the list row's letter
 * mark, which is not an avatar: it passes neutral colours and no outline (S142).
 */
@Composable
internal fun AvatarMark(
    identity: AppIdentity,
    modifier: Modifier = Modifier,
    tag: String = AVATAR_TAG,
    outlined: Boolean = true,
) {
    Surface(
        modifier = modifier
            .testTag(tag)
            .size(if (AppTheme.density == AppDensity.Compact) CompactAvatarSize else AvatarSize)
            .clearAndSetSemantics {},
        shape = identity.shape.outline(),
        color = identity.accent.container,
        contentColor = identity.accent.onContainer,
        border = if (outlined) BorderStroke(AvatarOutlineWidth, identity.accent.color) else null,
    ) {
        Box(contentAlignment = Alignment.Center) {
            AppText(
                text = identity.name.firstLetter(),
                style = AppTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
            )
        }
    }
}

/**
 * The four identity shapes for the owner's approval, each in an accent with a sample initial, then an avatar button.
 */
@Preview
@Composable
private fun AppAvatarPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val accents = AppTheme.accents
        val names = listOf(
            strings.sampleValue,
            strings.sampleRowTitle,
            strings.sampleRowTitleSecond,
        )
        val identities = listOf(
            AppIdentity(names[0], accents.terracotta, AppIdentityShape.Square),
            AppIdentity(names[1], accents.violet, AppIdentityShape.Arch),
            AppIdentity(names[2], accents.seaGreen, AppIdentityShape.Pill),
            AppIdentity(names[0], accents.mustard, AppIdentityShape.Diamond),
        )
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x4)) {
                identities.forEach { AppAvatar(it) }
            }
            AppAvatarButton(identities[0], strings.samplePeople, onClick = {})
        }
    }
}
