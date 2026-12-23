package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** Test tag on a counter row's name, which speaks the count too. */
internal const val COUNTER_NAME_TAG = "AppCounterRow.name"

/** Test tag on a counter row's number. */
internal const val COUNTER_NUMBER_TAG = "AppCounterRow.number"

/** The least width of the number and the room beside it, so the buttons keep their place from 0 to 99. */
private val CounterNumberMinWidth = 28.dp

/**
 * What a counter row shows and says: the tracker's [icon] and [name]; [decrease] and [increase], which name the two
 * buttons ("One less Caffeine", "One more Caffeine"); and [spoken], the name and the count as one text for the
 * current count ("Caffeine, 2").
 */
@Immutable
public data class AppCounterContent(
    val icon: AppIconSource,
    val name: String,
    val decrease: String,
    val increase: String,
    val spoken: String,
)

/** How a counter row behaves apart from its count: [enabled], the [maximum] where plus stops, and its [placement]. */
@Immutable
public data class AppCounterOptions(
    val enabled: Boolean = true,
    val maximum: Int = COUNT_MAXIMUM,
    val placement: AppChipPlacement = AppChipPlacement.Sheet,
)

/**
 * One counted tracker, such as Caffeine, as a row over the full width (`DESIGN_SYSTEM.md` section 11; design review
 * 05-b3, 05-b4): the icon, the name in `labelLarge`, minus, the [count] in `titleMedium` with tabular figures, and
 * plus. It is Material's `Surface` behind two [AppIconButton]s on Material's `IconButton` (UI-17), each a target of
 * the theme's minimum (A11Y-01), so the row is at least 48dp high (40dp at Compact density) and grows with its text
 * (UI-15); where the name's longest word would not fit beside the steps, they go under it (S1246). At 0 it has the
 * container of its placement, above 0 `primaryContainer` (context trackers design, section 2; S1244).
 *
 * A [count] of 0 is no use counted; there is no empty count. Minus is disabled at 0 and plus at
 * [AppCounterOptions.maximum]. [onCountChange] reports the new count; the caller keeps it. Screen readers read
 * [AppCounterContent.spoken] on the name, a polite live region, then the two buttons (A11Y-03). The number ticks up or
 * down, and cross-fades with reduced motion (A11Y-06). Not enabled, the text is at the disabled opacity and the buttons
 * have Material's disabled colours (S1020). The row follows the layout direction, so minus comes before plus from the
 * start. A step's focus ring reaches 4dp out of the row, so nothing around the row may clip closer. No haptic: the form plays it (S7). The metric count input, with its unit and no value, is [AppCountStepper].
 */
@Composable
public fun AppCounterRow(
    count: Int,
    onCountChange: (Int) -> Unit,
    content: AppCounterContent,
    modifier: Modifier = Modifier,
    options: AppCounterOptions = AppCounterOptions(),
) {
    val enabled = options.enabled
    val colors = AppTheme.colors
    val spacing = AppTheme.spacing
    val container by animateColorAsState(
        if (count > 0) colors.primaryContainer else options.placement.metricContainer(),
        AppTheme.motion.effects(),
        label = "counter container",
    )
    val onContainer = if (count > 0) colors.onPrimaryContainer else colors.onSurface
    val textColor = if (enabled) onContainer else onContainer.copy(alpha = DISABLED_ALPHA)
    Box(modifier.semantics { isTraversalGroup = true }, propagateMinConstraints = true) {
        // Behind the content and not around it, because a surface clips, and would cut the steps' focus rings.
        Surface(Modifier.matchParentSize(), shape = AppTheme.shapes.extraLarge, color = container) {}
        // The steps go under the name only when its longest word would not fit beside them, as at 200% text.
        FlowRow(
            modifier = Modifier.heightIn(min = spacing.minTouchTarget).padding(start = spacing.x3),
            horizontalArrangement = Arrangement.End,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                AppIcon(content.icon, contentDescription = null, tint = textColor)
                AppText(
                    text = content.name,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = spacing.x2, vertical = spacing.x1)
                        .clearAndSetSemantics {
                            testTag = COUNTER_NAME_TAG
                            contentDescription = content.spoken
                            liveRegion = LiveRegionMode.Polite
                        },
                    style = AppTheme.typography.labelLarge,
                    color = textColor,
                )
            }
            CompositionLocalProvider(LocalContentColor provides onContainer) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconButton(
                        icon = AppIcons.Remove,
                        contentDescription = content.decrease,
                        onClick = { onCountChange(count - 1) },
                        enabled = enabled && count > 0,
                    )
                    CounterNumber(count, textColor)
                    AppIconButton(
                        icon = AppIcons.Add,
                        contentDescription = content.increase,
                        onClick = { onCountChange(count + 1) },
                        enabled = enabled && count < options.maximum,
                    )
                }
            }
        }
    }
}

/** The number, silent because the name speaks it. */
@Composable
private fun CounterNumber(count: Int, color: Color) {
    val motion = AppTheme.motion
    AnimatedContent(
        targetState = count,
        modifier = Modifier.clearAndSetSemantics { testTag = COUNTER_NUMBER_TAG },
        transitionSpec = { counterTick(motion, up = targetState > initialState) },
        contentAlignment = Alignment.Center,
        label = "counter number",
    ) { shown ->
        AppText(
            text = shown.toString(),
            // The room is for the focus rings of the steps, which reach 4dp out of them.
            modifier = Modifier.widthIn(min = CounterNumberMinWidth).padding(horizontal = AppTheme.spacing.x1),
            style = AppTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
            color = color,
        )
    }
}

/**
 * The new number slides in from below when the count goes [up], from above when it goes down, or only cross-fades. A
 * change of its width follows [motion] too, so with reduced motion the steps jump to their new place.
 */
private fun counterTick(motion: AppMotion, up: Boolean): ContentTransform {
    val enter = fadeIn(motion.effects())
    val exit = fadeOut(motion.effects())
    val size = SizeTransform { _, _ -> motion.spatial() }
    // A spatial spec would still jump the old number out of its place before it fades.
    if (motion.isReduced) return ContentTransform(enter, exit, sizeTransform = size)
    val from = if (up) 1 else -1
    return ContentTransform(
        targetContentEnter = enter + slideInVertically(motion.spatial()) { it * from },
        initialContentExit = exit + slideOutVertically(motion.spatial()) { -it * from },
        sizeTransform = size,
    )
}

/** A counted tracker, one at 0, one at its maximum and a disabled one, in every preview variant. */
@Preview
@Composable
private fun AppCounterRowPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        fun content(count: Int) = AppCounterContent(
            icon = AppIcons.Caffeine,
            name = strings.sampleCounterName,
            decrease = strings.sampleCounterFewer,
            increase = strings.sampleCounterMore,
            spoken = strings.sampleCounter(count),
        )
        val off = AppCounterOptions(enabled = false)
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            AppCounterRow(SAMPLE_COUNT, onCountChange = {}, content = content(SAMPLE_COUNT))
            AppCounterRow(count = 0, onCountChange = {}, content = content(0))
            AppCounterRow(COUNT_MAXIMUM, onCountChange = {}, content = content(COUNT_MAXIMUM))
            AppCounterRow(SAMPLE_COUNT, onCountChange = {}, content = content(SAMPLE_COUNT), options = off)
        }
    }
}

/** The count the previews show. */
private const val SAMPLE_COUNT = 2
