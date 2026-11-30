package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Immutable

/** How an [AppTextField] behaves apart from its text, in one value so the field's parameter list stays short. */
@Immutable
public data class AppTextFieldOptions(
    val enabled: Boolean = true,
    val isError: Boolean = false,
    val singleLine: Boolean = true,
    val keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    val keyboardActions: KeyboardActions = KeyboardActions.Default,
    /** What is wrong with the text, shown under the field; set, it makes the field an error as [isError] does. */
    val errorMessage: String? = null,
)
