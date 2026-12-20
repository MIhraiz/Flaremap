package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

/**
 * The same chip as [AppChip] for a group of which only one can be chosen (the yes/no and duration chips of a metric
 * input): screen readers read a radio button, not a checkbox (S1036). [AppChip] keeps reading a checkbox everywhere
 * else.
 */
@Composable
internal fun AppRadioChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    options: AppChipOptions = AppChipOptions(),
) {
    ChipFrame(
        chip = chipSpec(label, selected, options),
        onClick = onClick,
        modifier = modifier,
        role = Role.RadioButton,
    )
}
