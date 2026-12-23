package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/** The durations the chips offer, in minutes: 15 min, 30 min, 1 h and 2 h (illness profiles design, section 3). */
public val DurationPresetMinutes: List<Int> = listOf(15, 30, 60, 120)

/** What a tap on a duration chip chooses. */
public sealed interface AppDurationChoice {
    /** One of the [DurationPresetMinutes]. */
    public data class Preset(val minutes: Int) : AppDurationChoice

    /** "Other": the form opens the hours and minutes picker (follow-up F7). */
    public data object Other : AppDurationChoice
}

/**
 * What a duration input says: its [name] for screen readers, the text of a chip for a number of minutes
 * ([presetLabel], called for each of [DurationPresetMinutes]) and the text of the last chip, [other]. The caller writes
 * [other], so it can show a value that is not one of the chips, "45 min" (S1023).
 */
@Immutable
public data class AppDurationTexts(val name: String, val other: String, val presetLabel: (Int) -> String)

/**
 * The duration metric input (`DESIGN_SYSTEM.md` section 11; illness profiles design, section 3, and review 04-b10):
 * [AppChip]s for the [DurationPresetMinutes] and "Other", on Material's `FilterChip` (UI-17), the chosen one marked by
 * `ic_check` so the choice is never colour alone (A11Y-04). Sizes, targets, wrapping at 200% text, the layout
 * direction and the placement are the yes/no chips' ([AppYesNoChips]).
 *
 * A [minutes] of null is no value (S49): no chip is chosen. A value that is not one of the chips chooses "Other", which
 * is the only way the input shows it. Tapping a chip reports it through [onChoose]: a preset with its minutes, and
 * "Other" with nothing more, because the hours and minutes picker it opens is not designed yet (follow-up F7;
 * `UNVERIFIED.md`, DR21). The input never clears; the metric header's "Clear" does (S1034). Screen readers read each
 * chip with its state,
 * inside a group named [AppDurationTexts.name] (A11Y-03).
 */
@Composable
public fun AppDurationChips(
    minutes: Int?,
    onChoose: (AppDurationChoice) -> Unit,
    texts: AppDurationTexts,
    modifier: Modifier = Modifier,
    options: AppMetricInputOptions = AppMetricInputOptions(),
) {
    val chipOptions = AppChipOptions(enabled = options.enabled, placement = options.placement)
    FlowRow(
        modifier = modifier
            .selectableGroup()
            .semantics { contentDescription = texts.name },
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
    ) {
        for (preset in DurationPresetMinutes) {
            AppRadioChip(
                label = texts.presetLabel(preset),
                selected = minutes == preset,
                onClick = { onChoose(AppDurationChoice.Preset(preset)) },
                options = chipOptions,
            )
        }
        AppRadioChip(
            label = texts.other,
            selected = minutes != null && minutes !in DurationPresetMinutes,
            onClick = { onChoose(AppDurationChoice.Other) },
            options = chipOptions,
        )
    }
}

/** The input with no value, a chip chosen, a value of its own and disabled, in every preview variant. */
@Preview
@Composable
private fun AppDurationChipsPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val custom = 45
        val texts = AppDurationTexts(strings.sampleMetric, strings.sampleOther, strings::sampleDuration)
        val ofCustom = texts.copy(other = strings.sampleDuration(custom))
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            AppDurationChips(minutes = null, onChoose = {}, texts = texts)
            AppDurationChips(minutes = 30, onChoose = {}, texts = texts)
            AppDurationChips(minutes = custom, onChoose = {}, texts = ofCustom)
            AppDurationChips(
                minutes = 60,
                onChoose = {},
                texts = texts,
                options = AppMetricInputOptions(enabled = false),
            )
        }
    }
}
