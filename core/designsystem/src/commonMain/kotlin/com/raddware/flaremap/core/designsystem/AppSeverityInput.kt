package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The number of severity bands that have a button: bands 1 to 5 (band 0 is the "None" chip). */
internal const val SEVERITY_BANDS = 5

/** Test tag on the large shape, which holds the value and its live region. */
internal const val SEVERITY_VALUE_TAG = "AppSeverityInput.value"

/** Test tag on a band button; the band, 1 to 5, follows. */
internal const val SEVERITY_BAND_TAG = "AppSeverityInput.band"

/** Test tag on the label under a band button; the band, 1 to 5, follows. */
internal const val SEVERITY_LABEL_TAG = "AppSeverityInput.label"

/** The large shape at Default and Compact density (`DESIGN_SYSTEM.md` section 5, "Large severity shape"). */
internal val LargeSeverityShape = 144.dp
internal val CompactLargeSeverityShape = 96.dp

/** A band button's side at Default and Compact density (section 5, "Severity button"). */
internal val SeverityButtonSize = 56.dp
internal val CompactSeverityButtonSize = 40.dp

/** The chosen band's ring in `primary` (section 11). */
internal val SeverityRingWidth = 3.dp

/** The lower value of [band], 1 to 5: 1, 3, 5, 7, 9. */
internal fun lowerOfBand(band: Int): Int = band * 2 - 1

/** The upper value of [band], 1 to 5: 2, 4, 6, 8, 10. */
internal fun upperOfBand(band: Int): Int = band * 2

/**
 * The value a tap on [band]'s button gives when the input holds [current]: the band's lower value first, the upper on
 * a second tap, and the lower again on a third (S1022).
 */
internal fun tapOnBand(band: Int, current: Int?): Int =
    if (current == lowerOfBand(band)) upperOfBand(band) else lowerOfBand(band)

/** A band such as 7 to 8 as shown under its button, kept low to high in right-to-left text (S457). */
internal fun bandLabel(band: Int): String = "\u2068${lowerOfBand(band)}\u2013${upperOfBand(band)}\u2069"

/**
 * The severity metric input, 0 to 10 (`DESIGN_SYSTEM.md` section 11): the large [AppSeverityShape] with the number in
 * `displaySmall` between a minus and a plus stepper (`ic_remove`, `ic_add`, [AppIconButton]s), five shape buttons with
 * "1-2" to "9-10" under them, and a "None" chip that sets 0.
 *
 * A [value] of null is no value, drawn as a dashed circle with a dash and read as [AppSeverityTexts.empty]; it is not 0
 * (S49, `UNVERIFIED.md` CR4). A first tap on a band's button gives its lower value, a second the upper, a third the
 * lower again (S1022). The steppers reach any value; minus is disabled at 0 and with no value, plus from no value gives
 * 1 (S1021) and is disabled at 10. The chosen band's button has a 3dp `primary` ring (never colour alone) and shows the
 * chosen value's colour; the others show their band's lower value's colour (`UNVERIFIED.md` CR3). The shapes keep their
 * size at 200% text (design review 06-a3). The lowest value is at the start in both directions and no shape mirrors.
 *
 * [onValueChange] reports the new value; the caller keeps it. The input never clears a value; the metric header's
 * "Clear" does (S1034). The large number is one polite live region (A11Y-03). No haptic: the form plays it (S7). Not
 * enabled, the input ignores taps and fades its shapes (the large one and the five buttons) to the disabled opacity in
 * their own colours, and shows the steppers and the chip in Material's disabled colours (S1020). The five buttons
 * shrink together, never below the target size, when the row would not fit its width (S1032). The row is measured
 * with `BoxWithConstraints`, so the input must not sit in a parent that measures with `IntrinsicSize`; and the "9-10"
 * label is within about 1dp of wrapping at 288dp and 200% text, so the labels do not wrap (`SeverityInputTest`).
 */
@Composable
public fun AppSeverityInput(
    value: Int?,
    onValueChange: (Int) -> Unit,
    texts: AppSeverityTexts,
    modifier: Modifier = Modifier,
    options: AppMetricInputOptions = AppMetricInputOptions(),
) {
    Column(
        modifier = modifier
            .selectableGroup()
            .semantics { contentDescription = texts.name },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x3),
    ) {
        ValueRow(value, onValueChange, texts, options)
        BandRow(value, onValueChange, texts, options)
        AppRadioChip(
            label = texts.none,
            selected = value == SEVERITY_MIN,
            onClick = { onValueChange(SEVERITY_MIN) },
            options = AppChipOptions(enabled = options.enabled, placement = options.placement),
        )
    }
}

/**
 * The five band buttons. They keep their size unless the row would not fit, then they shrink together, down to the
 * target size, so the row fits a 320dp window with its 16dp margins (S1032).
 */
@Composable
private fun BandRow(
    value: Int?,
    onValueChange: (Int) -> Unit,
    texts: AppSeverityTexts,
    options: AppMetricInputOptions,
) {
    val gap = AppTheme.spacing.x2
    val preferred = if (AppTheme.density == AppDensity.Compact) CompactSeverityButtonSize else SeverityButtonSize
    BoxWithConstraints(modifier = Modifier.alpha(if (options.enabled) 1f else DISABLED_ALPHA)) {
        val fitting = (maxWidth - gap * (SEVERITY_BANDS - 1)) / SEVERITY_BANDS
        val size = minOf(preferred, fitting).coerceAtLeast(AppTheme.spacing.minTouchTarget)
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            for (band in 1..SEVERITY_BANDS) {
                BandButton(
                    spec = BandSpec(band, size, texts.band(lowerOfBand(band), upperOfBand(band))),
                    value = value,
                    onClick = { onValueChange(tapOnBand(band, value)) },
                    options = options,
                )
            }
        }
    }
}

/** The large shape with its number between the minus and the plus stepper. */
@Composable
private fun ValueRow(
    value: Int?,
    onValueChange: (Int) -> Unit,
    texts: AppSeverityTexts,
    options: AppMetricInputOptions,
) {
    val enabled = options.enabled
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconButton(
            icon = AppIcons.Remove,
            contentDescription = texts.decrease,
            onClick = { if (value != null) onValueChange(value - 1) },
            enabled = enabled && value != null && value > SEVERITY_MIN,
        )
        AppSeverityShape(
            value = value,
            modifier = Modifier
                .size(if (AppTheme.density == AppDensity.Compact) CompactLargeSeverityShape else LargeSeverityShape)
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .testTag(SEVERITY_VALUE_TAG)
                .clearAndSetSemantics {
                    contentDescription = if (value == null) texts.empty else texts.value(value)
                    liveRegion = LiveRegionMode.Polite
                },
            parent = options.placement.metricSurface(),
        ) {
            AppText(
                text = value?.toString() ?: EMPTY_VALUE,
                style = AppTheme.typography.displaySmall.copy(textAlign = TextAlign.Center),
                color = if (value == null) AppTheme.colors.onSurfaceVariant else AppTheme.severity.onFill(value),
            )
        }
        AppIconButton(
            icon = AppIcons.Add,
            contentDescription = texts.increase,
            onClick = { onValueChange((value ?: SEVERITY_MIN) + 1) },
            enabled = enabled && (value ?: SEVERITY_MIN) < SEVERITY_MAX,
        )
    }
}

/** Which band a button is, how big it is and what it is read as. */
private data class BandSpec(val band: Int, val size: Dp, val description: String)

@Composable
private fun BandButton(spec: BandSpec, value: Int?, onClick: () -> Unit, options: AppMetricInputOptions) {
    val (band, size, description) = spec
    val colors = AppTheme.colors
    val severity = AppTheme.severity
    val selected = value != null && value != SEVERITY_MIN && severityBand(value) == band
    val fill = severity.fill(if (selected && value != null) value else lowerOfBand(band))
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = remember(band) { SeverityOutline(severityPosition(lowerOfBand(band))) }
    val border = when {
        selected -> BorderStroke(SeverityRingWidth, colors.primary)

        needsSeverityStroke(fill, options.placement.metricSurface()) ->
            BorderStroke(SeverityStrokeWidth, severity.stroke)

        else -> null
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // The box is the target and is not clipped, so a tap in a valley or a corner of the star still counts; the
        // star, its ring and the focus ring are drawn inside it.
        Box(
            modifier = Modifier
                .size(size)
                .testTag("$SEVERITY_BAND_TAG$band")
                .selectable(
                    selected = selected,
                    interactionSource = interaction,
                    indication = null,
                    enabled = options.enabled,
                    role = Role.RadioButton,
                    onClick = onClick,
                )
                .semantics { contentDescription = description },
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .focusRing(visible = focused, shape = shape, color = colors.onSurface),
                shape = shape,
                color = fill,
                border = border,
            ) {
                // Press and hover are drawn on the star, which clips them, and not on the square target.
                Box(Modifier.fillMaxSize().indication(interaction, LocalIndication.current))
            }
        }
        AppText(
            text = bandLabel(band),
            // Not wrapped when a little wider than its button, as "9-10" is at 288dp and 200% text: centred instead.
            modifier = Modifier
                .widthIn(min = size)
                .wrapContentWidth(unbounded = true)
                .clearAndSetSemantics { testTag = "$SEVERITY_LABEL_TAG$band" },
            style = AppTheme.typography.labelMedium.copy(textAlign = TextAlign.Center),
            color = colors.onSurface,
        )
    }
}

/** No value, each band's lower value, the last value, 0 and disabled with a value, in every preview variant. */
@Preview
@Composable
private fun AppSeverityInputPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val texts = AppSeverityTexts(
            name = strings.sampleMetric,
            none = strings.sampleNone,
            decrease = strings.sampleFewer,
            increase = strings.sampleMore,
            empty = strings.sampleNoValue,
            value = strings::sampleSeverityValue,
            band = strings::sampleSeverityBand,
        )
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x4)) {
            AppSeverityInput(value = null, onValueChange = {}, texts = texts)
            AppSeverityInput(value = SAMPLE_VALUE, onValueChange = {}, texts = texts)
            AppSeverityInput(value = SEVERITY_MAX, onValueChange = {}, texts = texts)
            AppSeverityInput(value = SEVERITY_MIN, onValueChange = {}, texts = texts)
            AppSeverityInput(
                value = SAMPLE_VALUE,
                onValueChange = {},
                texts = texts,
                options = AppMetricInputOptions(enabled = false),
            )
        }
    }
}

/** The value the previews choose: the lower of band 3 is 5, so 6 shows a chosen upper value. */
private const val SAMPLE_VALUE = 6
