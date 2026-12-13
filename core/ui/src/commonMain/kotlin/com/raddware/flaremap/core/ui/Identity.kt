package com.raddware.flaremap.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.designsystem.AccentColors
import com.raddware.flaremap.core.designsystem.AppIdentity
import com.raddware.flaremap.core.designsystem.AppIdentityShape
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape

/**
 * The mark of a person or an illness with [name], stored [accent] and [shape] (SPEC A1, A2; `DESIGN_SYSTEM.md` sections
 * 3.6 and 5.3), in the theme's colours. The one mapping from `core:model`'s types to the design system's identity,
 * shared by every feature that draws a person or an illness.
 */
@Composable
@ReadOnlyComposable
public fun identityOf(name: String, accent: Accent, shape: IdentityShape): AppIdentity =
    AppIdentity(name = name, accent = accent.colors(), shape = shape.toAppIdentityShape())

/** This accent's colours in the current theme. */
@Composable
@ReadOnlyComposable
public fun Accent.colors(): AccentColors {
    val accents = AppTheme.accents
    return when (this) {
        Accent.Terracotta -> accents.terracotta
        Accent.Olive -> accents.olive
        Accent.Violet -> accents.violet
        Accent.Blue -> accents.blue
        Accent.Rose -> accents.rose
        Accent.Mustard -> accents.mustard
        Accent.SeaGreen -> accents.seaGreen
    }
}

/** The design system's outline for this stored shape. */
public fun IdentityShape.toAppIdentityShape(): AppIdentityShape = when (this) {
    IdentityShape.Square -> AppIdentityShape.Square
    IdentityShape.Arch -> AppIdentityShape.Arch
    IdentityShape.Pill -> AppIdentityShape.Pill
    IdentityShape.Diamond -> AppIdentityShape.Diamond
}
