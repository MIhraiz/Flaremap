package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

/** The corner tokens (`DESIGN_SYSTEM.md` section 5.1), named after the Material 3 Expressive shape scale. */
@Immutable
public data class AppShapes(
    /** Heatmap cells. */
    val small: CornerBasedShape,
    /** Menus, tooltips. */
    val medium: CornerBasedShape,
    /** Swatches, small tiles. */
    val large: CornerBasedShape,
    /** Quick-log FAB. */
    val largeIncreased: CornerBasedShape,
    /** Cards. */
    val extraLarge: CornerBasedShape,
    /** Bottom sheet top corners, dialogs. */
    val extraLargeIncreased: CornerBasedShape,
    /** Buttons, chips, navigation pill. Avatars take their identity shape ([AppIdentityShape]). */
    val full: CornerBasedShape,
)

/** Material's `extraSmall` and `extraExtraLarge` are not in section 5.1 and keep Material's values. */
internal fun AppShapes.toMaterial(): Shapes = Shapes(
    small = small,
    medium = medium,
    large = large,
    largeIncreased = largeIncreased,
    extraLarge = extraLarge,
    extraLargeIncreased = extraLargeIncreased,
)

internal val DefaultShapes = AppShapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    largeIncreased = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
    extraLargeIncreased = RoundedCornerShape(32.dp),
    full = RoundedCornerShape(percent = 50),
)
