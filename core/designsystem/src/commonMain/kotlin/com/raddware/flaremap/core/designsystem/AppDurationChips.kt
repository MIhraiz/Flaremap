package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/** The durations the chips offer, in minutes: 15 min, 30 min, 1 h and 2 h (illness profiles design, section 3). */
public val DurationPresetMinutes: List<Int> = listOf(15, 30, 60, 120)

private const val SAMPLE_OWN_MINUTES = 80

/** What a tap on a duration chip chooses. */
public sealed interface AppDurationChoice {
    /** One of the [DurationPresetMinutes]. */
    public data class Preset(val minutes: Int) : AppDurationChoice

    /** "Other": the input without the fields only reports the tap (follow-up F7). */
    public data object Other : AppDurationChoice
}

/**
 * What a duration input says: its [name] for screen readers, the text of a chip for a number of minutes
 * ([presetLabel], called for each of [DurationPresetMinutes]) and the text of the last chip, [other]. The caller writes
 * [other], so it can show a value that is not one of the chips, "45 min" (S1023).
 */
@Immutable
public data class AppDurationTexts(val name: String, val other: String, val presetLabel: (Int) -> String)

/** What the duration input with the hours and minutes fields says: the [chips]' words and the [fields]' words. */
@Immutable
public data class AppDurationInputTexts(val chips: AppDurationTexts, val fields: AppDurationFieldTexts)

/**
 * The duration metric input (`DESIGN_SYSTEM.md` section 11; illness profiles design, section 3, and review 04-b10):
 * [AppChip]s for the [DurationPresetMinutes] and "Other", on Material's `FilterChip` (UI-17), the chosen one marked by
 * `ic_check` so the choice is never colour alone (A11Y-04). Sizes, targets, wrapping at 200% text, the layout
 * direction and the placement are the yes/no chips' ([AppYesNoChips]).
 *
 * This is the input without the hours and minutes fields. A [minutes] of null is no value (S49): no chip is chosen. A
 * value that is not one of the chips chooses "Other", which is the only way the input shows it. Tapping a chip reports
 * it through [onChoose]: a preset with its minutes, and "Other" with nothing more. The input never clears; the metric
 * header's "Clear" does (S1034). Screen readers read each chip with its state, inside a group named
 * [AppDurationTexts.name] (A11Y-03). The input with the fields takes an [AppDurationValue] instead.
 */
@Composable
public fun AppDurationChips(
    minutes: Int?,
    onChoose: (AppDurationChoice) -> Unit,
    texts: AppDurationTexts,
    modifier: Modifier = Modifier,
    options: AppMetricInputOptions = AppMetricInputOptions(),
) {
    DurationChipRow(
        texts = texts,
        chosen = ChosenChip(preset = minutes, other = minutes != null && minutes !in DurationPresetMinutes),
        onChoose = onChoose,
        options = options,
        modifier = modifier,
    )
}

/**
 * The duration metric input with the hours and minutes fields "Other" opens under the chips (follow-up F7; S532,
 * S1037, S1047): the chips as the input without them draws them, over the fields. The form keeps [value] whole
 * (MVI-01); each field keeps only its own text and cursor while the user types (UI-12). Every tap, text typed, leave of
 * the fields and Done goes to [onEvent], and the form applies it in order with [after], so a form that answers late
 * loses no typing. The error under the fields, a Save that waits ([canSave]), what Save stores ([savedMinutes]), the
 * header's "Clear" ([canClear]) and the minutes on "Other" ([otherMinutes]) all come from the one value, so they never
 * disagree; "Clear" is [AppDurationValue.None]. A form that replaces an open entry with another (a reset, another
 * record) wraps the input in `key(generation)`, as `DebouncedTextField` asks, so the fields start again from it.
 *
 * One chip is chosen at a time (A11Y-03): a preset when [value] is its minutes, "Other" while the fields are open or
 * for a value that is no preset, shown with the caller's [AppDurationTexts.other] (S1023). With the mouse, a press on
 * the chips takes focus at once; the fields wait for its release before they close, and a click on the open "Other"
 * chip gives focus back to the field that had it, so it changes nothing whatever the fields hold (S1037).
 */
@Composable
public fun AppDurationChips(
    value: AppDurationValue,
    onEvent: (AppDurationEvent) -> Unit,
    texts: AppDurationInputTexts,
    modifier: Modifier = Modifier,
    options: AppMetricInputOptions = AppMetricInputOptions(),
) {
    val chosen = when (value) {
        AppDurationValue.None -> ChosenChip(preset = null, other = false)
        is AppDurationValue.Chosen -> ChosenChip(value.minutes, other = value.minutes !in DurationPresetMinutes)
        is AppDurationValue.Entering -> ChosenChip(preset = null, other = true)
    }
    val focus = remember { DurationFieldFocus() }
    var held by remember { mutableStateOf(false) }
    val open = value is AppDurationValue.Entering
    Column(
        modifier = modifier.pointerInput(Unit) {
            // Seen before the chips see it, so a press that takes focus from the fields is known before they leave.
            awaitPointerEventScope {
                while (true) {
                    held = awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }
                }
            }
        },
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
    ) {
        DurationChipRow(
            texts = texts.chips,
            chosen = chosen,
            onChoose = { choice ->
                when (choice) {
                    is AppDurationChoice.Preset -> onEvent(AppDurationEvent.PresetChosen(choice.minutes))
                    AppDurationChoice.Other -> if (open) focus.restore() else onEvent(AppDurationEvent.OtherChosen)
                }
            },
            options = options,
        )
        if (value is AppDurationValue.Entering) {
            AppDurationFields(
                value = value,
                texts = texts.fields,
                onEvent = onEvent,
                state = DurationFieldsState(options.enabled, focus, held),
            )
        }
    }
}

/** Which chip is chosen: the preset of [preset] minutes, if it is one, and "Other" when [other]. */
private class ChosenChip(val preset: Int?, val other: Boolean)

@Composable
private fun DurationChipRow(
    texts: AppDurationTexts,
    chosen: ChosenChip,
    onChoose: (AppDurationChoice) -> Unit,
    options: AppMetricInputOptions,
    modifier: Modifier = Modifier,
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
                selected = chosen.preset == preset,
                onClick = { onChoose(AppDurationChoice.Preset(preset)) },
                options = chipOptions,
            )
        }
        AppRadioChip(
            label = texts.other,
            selected = chosen.other,
            onClick = { onChoose(AppDurationChoice.Other) },
            options = chipOptions,
        )
    }
}

/**
 * The input without the fields with no value, a chip chosen, a value of its own and disabled, and with the fields open
 * over 1 h 20 min, in every preview variant.
 */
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
            AppDurationChips(
                value = AppDurationValue.Chosen(SAMPLE_OWN_MINUTES).after(AppDurationEvent.OtherChosen),
                onEvent = {},
                texts = AppDurationInputTexts(
                    chips = texts.copy(other = strings.sampleDuration(SAMPLE_OWN_MINUTES)),
                    fields = strings.sampleDurationFieldTexts(),
                ),
            )
        }
    }
}
