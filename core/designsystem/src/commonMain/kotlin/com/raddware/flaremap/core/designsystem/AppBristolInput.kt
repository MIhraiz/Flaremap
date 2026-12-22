package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** The first Bristol stool type. */
public const val BRISTOL_MIN: Int = 1

/** The last Bristol stool type. */
public const val BRISTOL_MAX: Int = 7

/** How many buttons the first row holds; the rest are on the second. */
internal const val BRISTOL_FIRST_ROW = 4

/** Test tag on a Bristol button; the type follows. */
internal const val BRISTOL_BUTTON_TAG = "AppBristolInput.button"

/** A button's least size at Default density: the 48dp target wide, and 64dp high for its glyph and number (S1027). */
internal val BristolButtonMinWidth = 48.dp
internal val BristolButtonMinHeight = 64.dp

/** The same at Compact density (section 6.1): the touch minimum wide, and 56dp high (S1027). */
internal val CompactBristolButtonMinWidth = 40.dp
internal val CompactBristolButtonMinHeight = 56.dp

/** The widest a button grows when its row is given more room (S1027). */
internal val BristolButtonMaxWidth = 96.dp

/** The chosen button's ring in `primary` (`DESIGN_SYSTEM.md` section 11). */
internal val BristolRingWidth = 3.dp

/**
 * What a Bristol input says: its [name] for screen readers, and the spoken name of a type, [typeLabel], called for
 * each type from [BRISTOL_MIN] to [BRISTOL_MAX] ("Bristol type 4"). The number under each glyph is the digit itself.
 */
@Immutable
public data class AppBristolTexts(val name: String, val typeLabel: (Int) -> String)

/**
 * The Bristol metric input (`DESIGN_SYSTEM.md` section 11): seven buttons, each a glyph (`ic_bristol_1` to
 * `ic_bristol_7`) over its number, in two rows of four and three, each at least the theme's touch target wide (48dp,
 * 40dp at Compact density) and 64dp high (56dp). A button is Material's selectable `Surface` (UI-17) with `large`
 * corners in the container of its placement; the chosen one is `primaryContainer` with a 3dp `primary` ring, so the
 * choice is never colour alone, and the number is always shown, never the glyph alone (A11Y-04).
 *
 * A [type] of null is no value: no button is chosen (S49). Tapping a button reports its type through [onTypeChange],
 * chosen or not; the caller keeps it. Nothing clears a type back to none (`UNVERIFIED.md`, DR20). Screen readers read
 * each button as a radio button named by [AppBristolTexts.typeLabel] with its state, inside a group named
 * [AppBristolTexts.name]; the glyph is silent (A11Y-03). The rows follow the layout direction, so type 1 is at the
 * start, but a glyph never mirrors. Pressing, hovering and keyboard focus show Material's indication and the
 * focus ring. Not enabled, the input ignores taps and fades whole to the disabled opacity in its own colours (S1020).
 */
@Composable
public fun AppBristolInput(
    type: Int?,
    onTypeChange: (Int) -> Unit,
    texts: AppBristolTexts,
    modifier: Modifier = Modifier,
    options: AppMetricInputOptions = AppMetricInputOptions(),
) {
    val gap = AppTheme.spacing.x2
    val maxWidth = BristolButtonMaxWidth * BRISTOL_FIRST_ROW + gap * (BRISTOL_FIRST_ROW - 1)
    Column(
        modifier = modifier
            .widthIn(max = maxWidth)
            .selectableGroup()
            .semantics { contentDescription = texts.name }
            .alpha(if (options.enabled) 1f else DISABLED_ALPHA),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
    ) {
        val types = BRISTOL_MIN..BRISTOL_MAX
        for (row in types.chunked(BRISTOL_FIRST_ROW)) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
                for (value in row) {
                    BristolButton(
                        value = value,
                        selected = type == value,
                        label = texts.typeLabel(value),
                        onClick = { onTypeChange(value) },
                        options = options,
                    )
                }
                // The second row's three buttons are as wide as the first row's four.
                repeat(BRISTOL_FIRST_ROW - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun RowScope.BristolButton(
    value: Int,
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    options: AppMetricInputOptions,
) {
    val colors = AppTheme.colors
    val compact = AppTheme.density == AppDensity.Compact
    val container by animateColorAsState(
        if (selected) colors.primaryContainer else options.placement.bristolContainer(),
        AppTheme.motion.effects(),
        label = "bristol container",
    )
    val content = if (selected) colors.onPrimaryContainer else colors.onSurface
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.large
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = Modifier
            .weight(1f)
            .testTag("$BRISTOL_BUTTON_TAG$value")
            .focusRing(visible = focused, shape = shape, color = colors.onSurface)
            .widthIn(min = if (compact) CompactBristolButtonMinWidth else BristolButtonMinWidth)
            .heightIn(min = if (compact) CompactBristolButtonMinHeight else BristolButtonMinHeight)
            .semantics {
                role = Role.RadioButton
                contentDescription = label
            },
        enabled = options.enabled,
        shape = shape,
        color = container,
        contentColor = content,
        border = if (selected) BorderStroke(BristolRingWidth, colors.primary) else null,
        interactionSource = interaction,
    ) {
        Column(
            modifier = Modifier.padding(vertical = AppTheme.spacing.x1),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AppIcon(icon = AppIcons.bristol(value), contentDescription = null)
            AppText(
                text = value.toString(),
                style = AppTheme.typography.labelLarge.copy(textAlign = TextAlign.Center),
                color = content,
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun AppChipPlacement.bristolContainer() = when (this) {
    AppChipPlacement.Screen -> AppTheme.colors.surfaceContainer
    AppChipPlacement.Card -> AppTheme.colors.surface
    AppChipPlacement.Sheet -> AppTheme.colors.surfaceContainerHigh
}

/** No type, a chosen type, the last type, and disabled with a type, in every preview variant. */
@Preview
@Composable
private fun AppBristolInputPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val texts = AppBristolTexts(strings.sampleMetric, strings::sampleBristolType)
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x3)) {
            AppBristolInput(type = null, onTypeChange = {}, texts = texts)
            AppBristolInput(type = SAMPLE_TYPE, onTypeChange = {}, texts = texts)
            AppBristolInput(type = BRISTOL_MAX, onTypeChange = {}, texts = texts)
            AppBristolInput(
                type = SAMPLE_TYPE,
                onTypeChange = {},
                texts = texts,
                options = AppMetricInputOptions(enabled = false),
            )
        }
    }
}

/** The type the previews choose. */
private const val SAMPLE_TYPE = 4
