package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** The highest count the stepper reaches before plus is disabled (S1025). */
public const val COUNT_MAXIMUM: Int = 999

/** Test tag on the count's number. */
internal const val COUNT_VALUE_TAG = "AppCountStepper.value"

/** The least width of the number, so the buttons keep their place from 0 to 99. */
private val CountMinWidth = 64.dp

/** How a count input behaves apart from its value: [enabled], and the [maximum] at which plus is disabled (S1025). */
@Immutable
public data class AppCountOptions(val enabled: Boolean = true, val maximum: Int = COUNT_MAXIMUM)

/**
 * What a count input says. [name] names the input for screen readers; [decrease] and [increase] name the two buttons
 * ("One fewer", "One more"); [value] is the count read aloud with its unit, written by the caller for the current
 * count ("3 glasses"), and [empty] is what is read when there is no count; [unit] is shown under the number.
 */
@Immutable
public data class AppCountTexts(
    val name: String,
    val decrease: String,
    val increase: String,
    val value: String,
    val empty: String,
    val unit: String? = null,
)

/**
 * The count metric input (`DESIGN_SYSTEM.md` section 11; illness profiles design, section 3): `ic_remove`, the
 * number in `headlineMedium` with its [AppCountTexts.unit] beneath, and `ic_add`. The buttons are [AppIconButton]s
 * on Material's `IconButton` (UI-17), each a target of the theme's minimum (A11Y-01) with keyboard focus ring.
 * The row follows the layout direction, so minus is at the start, and the number keeps Western digits.
 *
 * A [count] of null is no value, drawn as "-" and read as [AppCountTexts.empty]; it is not 0 (S49). Minus is
 * disabled at 0 and with no value; plus from no value gives 1 (S1021) and is disabled at
 * [AppCountOptions.maximum] (S1025). The count is whole (S49). The number is one live region, so a change is
 * announced (A11Y-03). [onCountChange] reports the new count; the caller keeps it. The input never clears; the
 * metric header's "Clear" does (S1034). No haptic: the form plays it (S7).
 */
@Composable
public fun AppCountStepper(
    count: Int?,
    onCountChange: (Int) -> Unit,
    texts: AppCountTexts,
    modifier: Modifier = Modifier,
    options: AppCountOptions = AppCountOptions(),
) {
    val enabled = options.enabled
    val maximum = options.maximum
    val spacing = AppTheme.spacing
    Row(
        modifier = modifier.semantics {
            contentDescription = texts.name
            isTraversalGroup = true
        },
        horizontalArrangement = Arrangement.spacedBy(spacing.x2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconButton(
            icon = AppIcons.Remove,
            contentDescription = texts.decrease,
            onClick = { if (count != null) onCountChange(count - 1) },
            enabled = enabled && count != null && count > 0,
        )
        Column(
            modifier = Modifier
                .testTag(COUNT_VALUE_TAG)
                .widthIn(min = CountMinWidth)
                .clearAndSetSemantics {
                    contentDescription = if (count == null) texts.empty else texts.value
                    liveRegion = LiveRegionMode.Polite
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppText(
                text = count?.toString() ?: EMPTY_VALUE,
                style = AppTheme.typography.headlineMedium.copy(textAlign = TextAlign.Center),
                color = if (enabled) AppTheme.colors.onSurface else AppTheme.colors.onSurface.copy(DISABLED_ALPHA),
            )
            texts.unit?.let { unit ->
                AppText(
                    text = unit,
                    style = AppTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center),
                    color = AppTheme.colors.onSurfaceVariant.let { if (enabled) it else it.copy(DISABLED_ALPHA) },
                )
            }
        }
        AppIconButton(
            icon = AppIcons.Add,
            contentDescription = texts.increase,
            onClick = { onCountChange((count ?: 0) + 1) },
            enabled = enabled && (count ?: 0) < maximum,
        )
    }
}

/** What a number shows while it has no value (`DESIGN_SYSTEM.md` section 11, the severity input). */
internal const val EMPTY_VALUE = "\u2013"

/** The count the previews show. */
private const val SAMPLE_COUNT = 3

/** The stepper with no count, a count with a unit, zero, the highest count and disabled. */
@Preview
@Composable
private fun AppCountStepperPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        fun texts(count: Int?) = AppCountTexts(
            name = strings.sampleMetric,
            decrease = strings.sampleFewer,
            increase = strings.sampleMore,
            value = strings.sampleCountValue(count ?: 0),
            empty = strings.sampleNoValue,
            unit = strings.sampleUnit,
        )
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            AppCountStepper(count = null, onCountChange = {}, texts = texts(null))
            AppCountStepper(count = SAMPLE_COUNT, onCountChange = {}, texts = texts(SAMPLE_COUNT))
            AppCountStepper(count = 0, onCountChange = {}, texts = texts(0))
            AppCountStepper(count = COUNT_MAXIMUM, onCountChange = {}, texts = texts(COUNT_MAXIMUM))
            AppCountStepper(
                count = SAMPLE_COUNT,
                onCountChange = {},
                texts = texts(SAMPLE_COUNT),
                options = AppCountOptions(enabled = false),
            )
        }
    }
}
