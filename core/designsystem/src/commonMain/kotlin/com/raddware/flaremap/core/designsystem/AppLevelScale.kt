package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The lowest level of an [AppLevelScale]. */
public const val LEVEL_MIN: Int = 1

/** The highest level of an [AppLevelScale]. */
public const val LEVEL_MAX: Int = 5

/** Test tag on a level's button; the level follows. */
internal const val LEVEL_BUTTON_TAG = "AppLevelScale.button"

/** Test tag on a level's glyph, in the unmerged tree; the level follows. */
internal const val LEVEL_GLYPH_TAG = "AppLevelScale.glyph"

/** A level button's side at Default density (`DESIGN_SYSTEM.md` section 11) and at Compact (S1240). */
internal val LevelButtonSize = 56.dp
internal val CompactLevelButtonSize = 48.dp

/** The chosen level's ring in `primary` (section 11). */
internal val LevelRingWidth = 3.dp

/** The rising-bars glyph: the drawn box, its five bars and the gap between them (context trackers review). */
private val GlyphWidth = 28.dp
private val GlyphHeight = 20.dp
private val BarWidth = 4.dp
private val BarGap = 2.dp
private val BarCorner = 1.5.dp

/** The height of a bar the level does not reach, of the first bar it reaches, and what each next one adds (S1241). */
private val UnlitBarHeight = 4.dp
private val FirstBarHeight = 8.dp
private val BarRise = 3.dp

/**
 * What a level scale says. [name] names it for screen readers; [levelLabel] is the spoken name of each level from
 * [LEVEL_MIN] to [LEVEL_MAX] ("Stress, level 3 of 5"); [clear] is what a second tap on the chosen level does
 * ("Clear"); [lowest] and [highest] stand under the two ends ("Calm", "Very stressed").
 */
@Immutable
public data class AppLevelTexts(
    val name: String,
    val levelLabel: (Int) -> String,
    val clear: String,
    val lowest: String,
    val highest: String,
)

/**
 * The level scale of a tracker such as Stress (`DESIGN_SYSTEM.md` section 11; context trackers design, section 2): five
 * buttons, each a glyph of rising bars over its number, with a word under each end. It is neutral on purpose, never
 * the severity shapes or their colours, so a level is not read as a severity (design review 05-b2). A button is
 * Material's selectable `Surface` (UI-17) with `large` corners in the container of its placement; the chosen one is
 * `primaryContainer` with a 3dp `primary` ring (A11Y-04). The bars are drawn in code, as no icon is delivered for them
 * (05-b1).
 *
 * A [level] of null is no value: no button is chosen. A tap reports its level through [onLevelChange], and a tap on the
 * chosen level reports null, which clears it; the caller keeps the level. Each button is read by
 * [AppLevelTexts.levelLabel] with its state. It is a button and not a radio button, because Android offers no tap on a
 * chosen radio button, so a screen reader could not clear the level (S1242).
 *
 * The buttons are 56dp (48dp at Compact density), grow in height with their text (UI-15) and shrink together in width
 * when the row does not fit, to 51dp in a 320dp window with its margins. The row follows the layout direction, so level
 * 1 is at the start; the glyph never mirrors (S1241). Not enabled, the scale ignores taps and fades whole to the
 * disabled opacity in its own colours (S1020). No haptic: the form plays it (S7).
 */
@Composable
public fun AppLevelScale(
    level: Int?,
    onLevelChange: (Int?) -> Unit,
    texts: AppLevelTexts,
    modifier: Modifier = Modifier,
    options: AppMetricInputOptions = AppMetricInputOptions(),
) {
    val gap = AppTheme.spacing.x2
    Column(
        modifier = modifier
            .widthIn(max = levelButtonSize() * LEVEL_MAX + gap * (LEVEL_MAX - 1))
            .semantics {
                contentDescription = texts.name
                isTraversalGroup = true
            }
            .alpha(if (options.enabled) 1f else DISABLED_ALPHA),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            for (value in LEVEL_MIN..LEVEL_MAX) {
                LevelButton(
                    value = value,
                    selected = level == value,
                    onClick = { onLevelChange(value.takeUnless { it == level }) },
                    texts = texts,
                    options = options,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            EndLabel(texts.lowest, TextAlign.Start, Modifier.weight(1f))
            EndLabel(texts.highest, TextAlign.End, Modifier.weight(1f))
        }
    }
}

@Composable
private fun EndLabel(text: String, align: TextAlign, modifier: Modifier = Modifier) {
    AppText(
        text = text,
        modifier = modifier,
        style = AppTheme.typography.bodySmall.copy(textAlign = align),
        color = AppTheme.colors.onSurfaceVariant,
    )
}

@Composable
@ReadOnlyComposable
private fun levelButtonSize(): Dp =
    if (AppTheme.density == AppDensity.Compact) CompactLevelButtonSize else LevelButtonSize

@Composable
private fun RowScope.LevelButton(
    value: Int,
    selected: Boolean,
    onClick: () -> Unit,
    texts: AppLevelTexts,
    options: AppMetricInputOptions,
) {
    val colors = AppTheme.colors
    val container by animateColorAsState(
        if (selected) colors.primaryContainer else options.placement.metricContainer(),
        AppTheme.motion.effects(),
        label = "level container",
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
            .heightIn(min = levelButtonSize())
            .testTag("$LEVEL_BUTTON_TAG$value")
            .focusRing(visible = focused, shape = shape, color = colors.onSurface)
            .semantics {
                role = Role.Button
                contentDescription = texts.levelLabel(value)
                // Only the label; the action stays the surface's own.
                if (selected) onClick(label = texts.clear, action = null)
            },
        enabled = options.enabled,
        shape = shape,
        color = container,
        contentColor = content,
        border = if (selected) BorderStroke(LevelRingWidth, colors.primary) else null,
        interactionSource = interaction,
    ) {
        Column(
            modifier = Modifier.padding(vertical = AppTheme.spacing.x1),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier
                    .testTag("$LEVEL_GLYPH_TAG$value")
                    .size(GlyphWidth, GlyphHeight)
                    .risingBars(lit = value, color = content),
            )
            AppText(
                text = value.toString(),
                style = AppTheme.typography.labelLarge.copy(textAlign = TextAlign.Center),
                color = content,
            )
        }
    }
}

/** Five bars standing on the box's lower edge: the first [lit] rise in [color], the rest are low and faint. */
private fun Modifier.risingBars(lit: Int, color: Color): Modifier = drawBehind {
    val corner = CornerRadius(BarCorner.toPx())
    for (bar in 0 until LEVEL_MAX) {
        val isLit = bar < lit
        val height = (if (isLit) FirstBarHeight + BarRise * bar else UnlitBarHeight).toPx()
        drawRoundRect(
            color = if (isLit) color else color.copy(alpha = DISABLED_ALPHA),
            topLeft = Offset((BarWidth + BarGap).toPx() * bar, size.height - height),
            size = Size(BarWidth.toPx(), height),
            cornerRadius = corner,
        )
    }
}

/** No level, a chosen level, the highest, and disabled with a level, in every preview variant. */
@Preview
@Composable
private fun AppLevelScalePreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val texts = AppLevelTexts(
            name = strings.sampleLevelName,
            levelLabel = strings::sampleLevel,
            clear = strings.sampleClear,
            lowest = strings.sampleLowestLevel,
            highest = strings.sampleHighestLevel,
        )
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x4)) {
            AppLevelScale(level = null, onLevelChange = {}, texts = texts)
            AppLevelScale(level = SAMPLE_LEVEL, onLevelChange = {}, texts = texts)
            AppLevelScale(level = LEVEL_MAX, onLevelChange = {}, texts = texts)
            AppLevelScale(
                level = SAMPLE_LEVEL,
                onLevelChange = {},
                texts = texts,
                options = AppMetricInputOptions(enabled = false),
            )
        }
    }
}

/** The level the previews choose. */
private const val SAMPLE_LEVEL = 3
