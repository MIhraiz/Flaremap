package com.raddware.flaremap.core.ui

import androidx.compose.runtime.Immutable
import com.raddware.flaremap.core.designsystem.AppIconSource

/** The one action of an empty state: a tonal button with [label] and an optional leading [icon]. */
@Immutable
public class EmptyStateAction(
    public val label: String,
    public val onClick: () -> Unit,
    public val icon: AppIconSource? = null,
)
