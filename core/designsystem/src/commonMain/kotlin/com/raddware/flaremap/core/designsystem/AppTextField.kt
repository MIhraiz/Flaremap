package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldLabelPosition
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

/**
 * What an [AppTextField] that keeps its own text in a [TextFieldState] adds: a [placeholder] shown while it is empty,
 * with the label kept small above it so both show at once; an [input] filter applied to every edit; and [onDone], the
 * keyboard's action (Enter on desktop).
 */
internal class AppOwnTextOptions(
    val placeholder: String? = null,
    val input: InputTransformation? = null,
    val onDone: (() -> Unit)? = null,
)

/**
 * The same text field, keeping its own text and cursor in [state] (UI-12), on Material's `OutlinedTextField` for a
 * `TextFieldState` (UI-17). Its owner reads what is typed from [state].
 */
@Composable
internal fun AppTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    options: AppTextFieldOptions = AppTextFieldOptions(),
    own: AppOwnTextOptions = AppOwnTextOptions(),
) {
    val errorMessage = options.errorMessage
    val onDone = own.onDone
    OutlinedTextField(
        state = state,
        modifier = modifier.heightIn(min = AppTheme.spacing.minTouchTarget),
        enabled = options.enabled,
        textStyle = AppTheme.typography.bodyLarge,
        labelPosition = TextFieldLabelPosition.Cutout(isAlwaysMinimized = own.placeholder != null),
        label = { AppText(text = label, style = LocalTextStyle.current) },
        placeholder = own.placeholder?.let { text -> { AppText(text = text, style = LocalTextStyle.current) } },
        supportingText = errorMessage?.let { message -> { ErrorMessage(message) } },
        isError = options.isError || errorMessage != null,
        inputTransformation = own.input,
        keyboardOptions = options.keyboardOptions,
        onKeyboardAction = onDone?.let { done -> KeyboardActionHandler { done() } },
        lineLimits = if (options.singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.Default,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = AppTheme.colors.outline,
            focusedBorderColor = AppTheme.colors.primary,
        ),
    )
}

@Composable
internal fun ErrorMessage(message: String, modifier: Modifier = Modifier) {
    val color = AppTheme.colors.error
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The words say the same, so the icon only decorates (A11Y-03).
        AppIcon(AppIcons.Warning, contentDescription = null, tint = color, size = AppIconSize.Small)
        AppText(text = message, style = AppTheme.typography.bodySmall, color = color)
    }
}
