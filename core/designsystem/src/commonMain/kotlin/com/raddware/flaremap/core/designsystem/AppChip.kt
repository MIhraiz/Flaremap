package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** Where a chip sits, which gives its unselected container (`DESIGN_SYSTEM.md` section 3.2). */
public enum class AppChipPlacement {
    /** On the screen's `surface`: the chip is `surfaceContainer`. */
    Screen,

    /** On a card's `surfaceContainer`: the chip is `surface`. */
    Card,

    /** In a sheet, dialog or side pane (`surfaceContainerLow`): the chip is `surfaceContainerHigh`. */
    Sheet,
}

/** How an [AppChip] looks and behaves apart from its label and selection, in one value (BUILD-04). */
@Immutable
public data class AppChipOptions(
    val enabled: Boolean = true,
    /** Shown before the label while the chip is not selected; a selected chip shows `ic_check` instead (S112). */
    val leadingIcon: AppIconSource? = null,
    val placement: AppChipPlacement = AppChipPlacement.Screen,
)

/** Test tag on a chip's own leading icon, or an identity chip's shape mark. */
internal const val CHIP_LEADING_TAG = "chip-leading"

/** Test tag on a selected chip's check. */
internal const val CHIP_CHECK_TAG = "chip-check"

/** A chip's minimum height at Default density, and at Compact (`DESIGN_SYSTEM.md` sections 6 and 6.1). */
internal val ChipHeight = 32.dp
internal val CompactChipHeight = 28.dp

/** The identity shape, in the accent, that marks an unselected identity chip: it replaces the 8dp dot (S113, S536). */
internal val IdentityChipMarkSize = 12.dp

/** The accent outline of a selected identity chip (`DESIGN_SYSTEM.md` section 11; design review 06-b5). */
internal val IllnessChipOutline = 2.dp

/**
 * A chip that is selected or not (`DESIGN_SYSTEM.md` section 11): Material's `FilterChip` (UI-17), at least 32dp high
 * (28dp at Compact density, section 6.1) with
 * `full` corners and its [label] in `labelMedium`. Unselected it takes the container of its placement (section 3.2)
 * and no outline (S111); selected it is `primaryContainer` with `ic_check` at 18dp in `onPrimaryContainer`, so the
 * selection is never colour alone (A11Y-04). The container cross-fades and Material brings the check in on the motion
 * scheme, so with reduced motion the colour still fades and the check appears at once (section 7).
 *
 * Screen readers read a checkbox named [label] with its selected state (A11Y-03). The touch target is at least the
 * theme's minimum (48dp, 40dp at Compact density; A11Y-01) around the chip, and [modifier] applies to the target.
 * The chip grows with its text (UI-15). A disabled chip takes Material's disabled colours. Keyboard focus draws the
 * focus ring around the chip.
 */
@Composable
public fun AppChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    options: AppChipOptions = AppChipOptions(),
) {
    ChipFrame(chip = chipSpec(label, selected, options), onClick = onClick, modifier = modifier)
}

@Composable
internal fun chipSpec(label: String, selected: Boolean, options: AppChipOptions): ChipSpec {
    val colors = AppTheme.colors
    val ownIcon = options.leadingIcon
    return ChipSpec(
        label = label,
        selected = selected,
        enabled = options.enabled,
        look = ChipLook(
            container = if (selected) colors.primaryContainer else options.placement.container(),
            content = if (selected) colors.onPrimaryContainer else colors.onSurface,
            outline = null,
        ),
        leading = when {
            selected -> checkIcon()
            ownIcon != null -> ownIcon(ownIcon)
            else -> null
        },
    )
}

/**
 * An identity's chip (check-in's illnesses and the person editor's colours; `DESIGN_SYSTEM.md` section 11, the owner's
 * exception of design review 06-b5): the same chip, always with the [identity]'s name. Unselected it is
 * `surfaceContainerHigh`, as it sits in a sheet, with the identity's shape at 12dp in its accent where the dot was
 * (owner, 2026-12-13, S536); selected it is the accent's container pair with `ic_check` and a 2dp outline in the
 * accent, so neither the accent nor the selection is colour alone (A11Y-04). Several can be selected.
 *
 * Not [enabled] (an archived illness's colour), it ignores taps and screen readers read it as disabled; the whole chip
 * fades to Material's disabled opacity in its own colours, so the accent, the mark and the check still show which
 * colour it is (illness profiles design, deviation 3).
 */
@Composable
public fun AppIdentityChip(
    identity: AppIdentity,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = AppTheme.colors
    val accent = identity.accent
    ChipFrame(
        chip = ChipSpec(
            label = identity.name,
            selected = selected,
            enabled = enabled,
            look = ChipLook(
                container = if (selected) accent.container else colors.surfaceContainerHigh,
                content = if (selected) accent.onContainer else colors.onSurface,
                outline = if (selected) BorderStroke(IllnessChipOutline, accent.color) else null,
            ),
            leading = if (selected) {
                checkIcon()
            } else {
                { IdentityMark(accent.color, identity.shape, Modifier.testTag(CHIP_LEADING_TAG)) }
            },
            fadesWhole = true,
        ),
        onClick = onClick,
        modifier = modifier,
    )
}

/** A chip's colours in its current state; [outline] null draws none. */
internal class ChipLook(val container: Color, val content: Color, val outline: BorderStroke?)

/**
 * What a chip shows; [leading] draws in the content colour Material gives it, which follows [enabled]. With
 * [fadesWhole], a disabled chip keeps its [look] and fades whole to [DISABLED_ALPHA] in place of Material's disabled
 * colours.
 */
internal class ChipSpec(
    val label: String,
    val selected: Boolean,
    val enabled: Boolean,
    val look: ChipLook,
    val leading: (@Composable () -> Unit)?,
    val fadesWhole: Boolean = false,
)

/** Material's opacity for disabled content, given to a control that fades whole in its own colours when disabled. */
internal const val DISABLED_ALPHA = 0.38f

/**
 * Material's `FilterChip` showing [chip], inside a box that keeps the touch target (A11Y-01). The chip itself is given
 * no minimum target, so the box holds the target and the chip keeps its own size: the focus ring then follows the
 * chip, not the target, as the icon button does at Compact density. The chip's minimum height is a minimum
 * constraint, which Material's own 32dp minimum gives way to, so the chip still grows with its text.
 */
@Composable
internal fun ChipFrame(chip: ChipSpec, onClick: () -> Unit, modifier: Modifier = Modifier, role: Role? = null) {
    val look = chip.look
    val motion = AppTheme.motion
    val container by animateColorAsState(look.container, motion.effects(), label = "chip container")
    val content by animateColorAsState(look.content, motion.effects(), label = "chip content")
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.full
    val fades = chip.fadesWhole && !chip.enabled
    Box(modifier.minimumInteractiveComponentSize(), contentAlignment = Alignment.Center) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
            FilterChip(
                selected = chip.selected,
                onClick = onClick,
                // The label and icon take Material's content colour, its disabled one included.
                label = { AppText(text = chip.label, style = AppTheme.typography.labelMedium) },
                modifier = Modifier
                    .focusRing(visible = focused, shape = shape, color = AppTheme.colors.onSurface)
                    .heightIn(min = if (AppTheme.density == AppDensity.Compact) CompactChipHeight else ChipHeight)
                    .then(role?.let { chosen -> Modifier.semantics { this.role = chosen } } ?: Modifier)
                    .alpha(if (fades) DISABLED_ALPHA else 1f),
                enabled = chip.enabled,
                leadingIcon = chip.leading,
                shape = shape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = container,
                    labelColor = content,
                    iconColor = content,
                    selectedContainerColor = container,
                    selectedLabelColor = content,
                    selectedLeadingIconColor = content,
                ).let { if (chip.fadesWhole) it.keptWhenDisabled(container, content) else it },
                border = look.outline,
                horizontalArrangement = FilterChipDefaults.horizontalArrangement(AppTheme.spacing.x1Half),
                interactionSource = interaction,
            )
        }
    }
}

/** These colours with the disabled ones the same as the enabled [container] and [content]. */
private fun SelectableChipColors.keptWhenDisabled(container: Color, content: Color): SelectableChipColors = copy(
    disabledContainerColor = container,
    disabledLabelColor = content,
    disabledLeadingIconColor = content,
    disabledSelectedContainerColor = container,
)

/** The check of a selected chip, as a chip's leading content. */
private fun checkIcon(): @Composable () -> Unit = { ChipIcon(AppIcons.Check, CHIP_CHECK_TAG) }

/** A chip's own [icon], as its leading content. */
private fun ownIcon(icon: AppIconSource): @Composable () -> Unit = { ChipIcon(icon, CHIP_LEADING_TAG) }

@Composable
private fun ChipIcon(icon: AppIconSource, tag: String) {
    AppIcon(icon = icon, contentDescription = null, modifier = Modifier.testTag(tag), size = AppIconSize.Small)
}

@Composable
internal fun IdentityMark(color: Color, shape: AppIdentityShape, modifier: Modifier = Modifier) {
    Box(modifier.size(IdentityChipMarkSize).background(color, shape.outline()))
}

@Composable
@ReadOnlyComposable
private fun AppChipPlacement.container(): Color = when (this) {
    AppChipPlacement.Screen -> AppTheme.colors.surfaceContainer
    AppChipPlacement.Card -> AppTheme.colors.surface
    AppChipPlacement.Sheet -> AppTheme.colors.surfaceContainerHigh
}

/** Chips unselected and selected, with an icon and disabled; identity chips in two accents and shapes, and disabled. */
@Preview
@Composable
private fun AppChipPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val first = strings.sampleRowTitle
        val second = strings.sampleRowTitleSecond
        val accents = AppTheme.accents
        Column {
            FlowRow {
                AppChip(first, selected = false, onClick = {})
                AppChip(second, selected = true, onClick = {})
                AppChip(first, selected = false, onClick = {}, options = AppChipOptions(leadingIcon = AppIcons.Back))
                AppChip(first, selected = false, onClick = {}, options = AppChipOptions(enabled = false))
            }
            FlowRow {
                AppIdentityChip(AppIdentity(first, accents.terracotta, AppIdentityShape.Arch), false, onClick = {})
                AppIdentityChip(AppIdentity(first, accents.terracotta, AppIdentityShape.Arch), true, onClick = {})
                AppIdentityChip(AppIdentity(second, accents.blue, AppIdentityShape.Diamond), false, onClick = {})
                AppIdentityChip(AppIdentity(second, accents.blue, AppIdentityShape.Diamond), true, onClick = {})
            }
            FlowRow {
                val disabled = AppIdentity(first, accents.terracotta, AppIdentityShape.Arch)
                AppIdentityChip(disabled, false, onClick = {}, enabled = false)
                AppIdentityChip(disabled, true, onClick = {}, enabled = false)
            }
        }
    }
}
