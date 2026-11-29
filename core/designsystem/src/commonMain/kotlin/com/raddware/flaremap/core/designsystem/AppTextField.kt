package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A text field with its border in `outline` (`DESIGN_SYSTEM.md` section 3.2). It holds no text of its own;
 * `DebouncedTextField` in `core:ui` keeps the typed text (UI-12). At least 48dp high, it grows with its text
 * (A11Y-01, UI-15).
 */
@Composable
public fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    options: AppTextFieldOptions = AppTextFieldOptions(),
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.heightIn(min = AppTheme.spacing.minTouchTarget),
        enabled = options.enabled,
        textStyle = AppTheme.typography.bodyLarge,
        // The field provides the label's style as it moves between resting and floating.
        label = { AppText(text = label, style = LocalTextStyle.current) },
        isError = options.isError,
        keyboardOptions = options.keyboardOptions,
        keyboardActions = options.keyboardActions,
        singleLine = options.singleLine,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = AppTheme.colors.outline,
            focusedBorderColor = AppTheme.colors.primary,
        ),
    )
}
