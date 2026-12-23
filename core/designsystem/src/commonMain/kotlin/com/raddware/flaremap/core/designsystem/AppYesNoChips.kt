package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/**
 * The yes/no metric input (`DESIGN_SYSTEM.md` section 11; illness profiles design, section 3, and review 04-b10): two
 * [AppChip]s, "Yes" first, with the chosen one marked by `ic_check`, so the choice is never colour alone (A11Y-04).
 * Material's `FilterChip` is the chip (UI-17), so each has the chip's 32dp height (28dp at Compact density) inside a
 * touch target of the theme's minimum (A11Y-01) and keyboard focus draws the focus ring around it.
 *
 * A [value] of null is no value: neither chip is chosen, which is not "No" (S49). Tapping a chip reports its answer
 * through [onValueChange], whether or not it is chosen; the caller keeps the value. The input never clears; the metric
 * header's "Clear" does (S1034). The chips wrap onto a second line when they do not fit, as at 200% text (UI-15), and
 * follow
 * the layout direction, so "Yes" is at the start in both. Screen readers read each chip named by its text with its
 * state, inside a group named [AppYesNoTexts.name] (A11Y-03). The input has no haptic: the form plays it (S7).
 */
@Composable
public fun AppYesNoChips(
    value: Boolean?,
    onValueChange: (Boolean) -> Unit,
    texts: AppYesNoTexts,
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
        AppRadioChip(texts.yes, selected = value == true, onClick = { onValueChange(true) }, options = chipOptions)
        AppRadioChip(texts.no, selected = value == false, onClick = { onValueChange(false) }, options = chipOptions)
    }
}

/** The input with no value, with each answer, and disabled with an answer. */
@Preview
@Composable
private fun AppYesNoChipsPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val texts = AppYesNoTexts(strings.sampleMetric, strings.sampleYes, strings.sampleNo)
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            AppYesNoChips(value = null, onValueChange = {}, texts = texts)
            AppYesNoChips(value = true, onValueChange = {}, texts = texts)
            AppYesNoChips(value = false, onValueChange = {}, texts = texts)
            AppYesNoChips(
                value = true,
                onValueChange = {},
                texts = texts,
                options = AppMetricInputOptions(enabled = false),
            )
        }
    }
}
