package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * A text field with its border in `outline` (`DESIGN_SYSTEM.md` section 3.2) and Material's floating label inside it
 * (owner, 2026-11-30). It holds no text of its own; `DebouncedTextField` in `core:ui` keeps the typed text (UI-12). At
 * least 48dp high (Material's field is 56dp), it grows with its text (A11Y-01, UI-15). An
 * [AppTextFieldOptions.errorMessage] shows under the field after `ic_warning` in `error` (section 8.5), so the error
 * is never colour alone (A11Y-04).
 */
@Composable
public fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    options: AppTextFieldOptions = AppTextFieldOptions(),
) {
    val errorMessage = options.errorMessage
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.heightIn(min = AppTheme.spacing.minTouchTarget),
        enabled = options.enabled,
        textStyle = AppTheme.typography.bodyLarge,
        // The field provides the label's style as it moves between resting and floating.
        label = { AppText(text = label, style = LocalTextStyle.current) },
        supportingText = errorMessage?.let { message -> { ErrorMessage(message) } },
        isError = options.isError || errorMessage != null,
        keyboardOptions = options.keyboardOptions,
        keyboardActions = options.keyboardActions,
        singleLine = options.singleLine,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = AppTheme.colors.outline,
            focusedBorderColor = AppTheme.colors.primary,
        ),
    )
}

@Composable
private fun ErrorMessage(message: String) {
    val color = AppTheme.colors.error
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The words say the same, so the icon only decorates (A11Y-03).
        AppIcon(AppIcons.Warning, contentDescription = null, tint = color, size = AppIconSize.Small)
        AppText(text = message, style = AppTheme.typography.bodySmall, color = color)
    }
}
