package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/** Test tag on the "Clear" button. */
internal const val METRIC_CLEAR_TAG = "AppMetricHeader.clear"

/**
 * What a metric header says: the metric's [name], the visible [clear] label ("Clear"), what a screen reader reads for
 * the button, [clearDescription], which names the metric ("Clear Itch"), and an optional [helper] line under the name
 * ("From the last entry").
 */
@Immutable
public data class AppMetricHeaderTexts(
    val name: String,
    val clear: String,
    val clearDescription: String,
    val helper: String? = null,
)

/**
 * The header over a metric input, the same for every input type (S1034; owner, 2026-12-22, "A small Clear button"): the
 * metric's name in `titleMedium`, an optional helper line in `bodySmall` `onSurfaceVariant` (the check-in's "From the
 * last entry", `docs/designs/check-in/HANDOFF.md` section 2), and at the end Material's
 * `TextButton` "Clear" that takes the metric back to no value. The same header goes over every input type, and the
 * inputs themselves never clear (S1034).
 *
 * The button shows only when [hasValue]; without one its place stays, drawn invisible and silent, so the layout does
 * not move when a value is chosen or cleared. It reads as [AppMetricHeaderTexts.clearDescription], which names the
 * metric, and is at least the theme's minimum target (A11Y-01); the name and helper wrap at 200% text (UI-15). Not
 * [enabled], the button takes Material's disabled colours and ignores taps. Keyboard focus draws the focus ring.
 */
@Composable
public fun AppMetricHeader(
    texts: AppMetricHeaderTexts,
    hasValue: Boolean,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            AppText(text = texts.name, style = AppTheme.typography.titleMedium, color = AppTheme.colors.onSurface)
            texts.helper?.let {
                AppText(text = it, style = AppTheme.typography.bodySmall, color = AppTheme.colors.onSurfaceVariant)
            }
        }
        ClearButton(texts, hasValue, onClear, enabled)
    }
}

@Composable
private fun ClearButton(texts: AppMetricHeaderTexts, hasValue: Boolean, onClear: () -> Unit, enabled: Boolean) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.full
    val target = AppTheme.spacing.minTouchTarget
    // The box keeps the button's place and size. Without a value it is drawn invisible and its semantics are cleared,
    // so the button is silent and nothing moves when a value is chosen or cleared.
    val place = Modifier.sizeIn(minWidth = target, minHeight = target)
    Box(
        modifier = if (hasValue) place else place.alpha(0f).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        TextButton(
            onClick = onClear,
            modifier = Modifier
                .testTag(METRIC_CLEAR_TAG)
                .sizeIn(minWidth = target, minHeight = target)
                .semantics { contentDescription = texts.clearDescription }
                .focusRing(visible = focused && hasValue, shape = shape, color = AppTheme.colors.onSurface),
            enabled = enabled && hasValue,
            shape = shape,
            colors = ButtonDefaults.textButtonColors(contentColor = AppTheme.colors.primary),
            interactionSource = interaction,
        ) {
            AppText(text = texts.clear, style = AppTheme.typography.labelLarge.copy(textAlign = TextAlign.Center))
        }
    }
}

/** No value, a value, a value with the helper line, and disabled with a value, in every preview variant. */
@Preview
@Composable
private fun AppMetricHeaderPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val plain = AppMetricHeaderTexts(
            name = strings.sampleMetric,
            clear = strings.sampleClear,
            clearDescription = strings.sampleClearMetric(strings.sampleMetric),
        )
        val withHelper = plain.copy(helper = strings.sampleFromLastEntry)
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x4)) {
            AppMetricHeader(plain, hasValue = false, onClear = {})
            AppMetricHeader(plain, hasValue = true, onClear = {})
            AppMetricHeader(withHelper, hasValue = true, onClear = {})
            AppMetricHeader(withHelper, hasValue = true, onClear = {}, enabled = false)
        }
    }
}
