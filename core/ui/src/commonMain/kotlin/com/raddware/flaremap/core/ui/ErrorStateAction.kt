package com.raddware.flaremap.core.ui

import androidx.compose.runtime.Immutable
import com.raddware.flaremap.core.designsystem.AppIconSource

/**
 * The one action of an error state, fitting its failure (UI-16): a tonal button with [label] and an optional leading
 * [icon], such as "Try again" with `AppIcons.Retry`, or "Back" with none.
 */
@Immutable
public class ErrorStateAction(
    public val label: String,
    public val onClick: () -> Unit,
    public val icon: AppIconSource? = null,
)
