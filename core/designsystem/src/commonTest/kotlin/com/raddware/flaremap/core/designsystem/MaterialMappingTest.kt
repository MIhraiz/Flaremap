package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

/** Each project token reaches the Material slot of the same name, so Material components draw with it. */
class MaterialMappingTest {
    @Test
    fun everyColourRoleReachesItsMaterialRole() {
        var next = 0L
        fun distinct() = Color(0xFF000000 + ++next)
        val colors = AppColors(
            primary = distinct(), onPrimary = distinct(), primaryContainer = distinct(),
            onPrimaryContainer = distinct(), secondary = distinct(), onSecondary = distinct(),
            secondaryContainer = distinct(), onSecondaryContainer = distinct(), tertiary = distinct(),
            onTertiary = distinct(), tertiaryContainer = distinct(), onTertiaryContainer = distinct(),
            error = distinct(), onError = distinct(), errorContainer = distinct(), onErrorContainer = distinct(),
            background = distinct(), onBackground = distinct(), surface = distinct(), onSurface = distinct(),
            surfaceVariant = distinct(), onSurfaceVariant = distinct(), surfaceDim = distinct(),
            surfaceBright = distinct(), surfaceContainerLowest = distinct(), surfaceContainerLow = distinct(),
            surfaceContainer = distinct(), surfaceContainerHigh = distinct(), surfaceContainerHighest = distinct(),
            outline = distinct(), outlineVariant = distinct(), inverseSurface = distinct(),
            inverseOnSurface = distinct(), inversePrimary = distinct(), scrim = distinct(), surfaceTint = distinct(),
            primaryFixed = distinct(), primaryFixedDim = distinct(), onPrimaryFixed = distinct(),
            onPrimaryFixedVariant = distinct(), secondaryFixed = distinct(), secondaryFixedDim = distinct(),
            onSecondaryFixed = distinct(), onSecondaryFixedVariant = distinct(), tertiaryFixed = distinct(),
            tertiaryFixedDim = distinct(), onTertiaryFixed = distinct(), onTertiaryFixedVariant = distinct(),
        )

        val scheme = colors.toColorScheme()

        val expected = listOf(
            colors.primary, colors.onPrimary, colors.primaryContainer, colors.onPrimaryContainer,
            colors.secondary, colors.onSecondary, colors.secondaryContainer, colors.onSecondaryContainer,
            colors.tertiary, colors.onTertiary, colors.tertiaryContainer, colors.onTertiaryContainer,
            colors.error, colors.onError, colors.errorContainer, colors.onErrorContainer,
            colors.background, colors.onBackground, colors.surface, colors.onSurface,
            colors.surfaceVariant, colors.onSurfaceVariant, colors.surfaceDim, colors.surfaceBright,
            colors.surfaceContainerLowest, colors.surfaceContainerLow, colors.surfaceContainer,
            colors.surfaceContainerHigh, colors.surfaceContainerHighest, colors.outline, colors.outlineVariant,
            colors.inverseSurface, colors.inverseOnSurface, colors.inversePrimary, colors.scrim, colors.surfaceTint,
            colors.primaryFixed, colors.primaryFixedDim, colors.onPrimaryFixed, colors.onPrimaryFixedVariant,
            colors.secondaryFixed, colors.secondaryFixedDim, colors.onSecondaryFixed, colors.onSecondaryFixedVariant,
            colors.tertiaryFixed, colors.tertiaryFixedDim, colors.onTertiaryFixed, colors.onTertiaryFixedVariant,
        )
        val actual = listOf(
            scheme.primary, scheme.onPrimary, scheme.primaryContainer, scheme.onPrimaryContainer,
            scheme.secondary, scheme.onSecondary, scheme.secondaryContainer, scheme.onSecondaryContainer,
            scheme.tertiary, scheme.onTertiary, scheme.tertiaryContainer, scheme.onTertiaryContainer,
            scheme.error, scheme.onError, scheme.errorContainer, scheme.onErrorContainer,
            scheme.background, scheme.onBackground, scheme.surface, scheme.onSurface,
            scheme.surfaceVariant, scheme.onSurfaceVariant, scheme.surfaceDim, scheme.surfaceBright,
            scheme.surfaceContainerLowest, scheme.surfaceContainerLow, scheme.surfaceContainer,
            scheme.surfaceContainerHigh, scheme.surfaceContainerHighest, scheme.outline, scheme.outlineVariant,
            scheme.inverseSurface, scheme.inverseOnSurface, scheme.inversePrimary, scheme.scrim, scheme.surfaceTint,
            scheme.primaryFixed, scheme.primaryFixedDim, scheme.onPrimaryFixed, scheme.onPrimaryFixedVariant,
            scheme.secondaryFixed, scheme.secondaryFixedDim, scheme.onSecondaryFixed, scheme.onSecondaryFixedVariant,
            scheme.tertiaryFixed, scheme.tertiaryFixedDim, scheme.onTertiaryFixed, scheme.onTertiaryFixedVariant,
        )
        assertEquals(48, expected.toSet().size)
        assertEquals(expected, actual)
    }

    @Test
    fun everyTypeRoleReachesItsMaterialRole() {
        var next = 0
        fun distinct() = TextStyle(fontSize = (++next).sp)
        val typography = AppTypography(
            displayLarge = distinct(), displayMedium = distinct(), displaySmall = distinct(),
            headlineLarge = distinct(), headlineMedium = distinct(), headlineSmall = distinct(),
            titleLarge = distinct(), titleMedium = distinct(), titleSmall = distinct(),
            bodyLarge = distinct(), bodyMedium = distinct(), bodySmall = distinct(),
            labelLarge = distinct(), labelMedium = distinct(), labelSmall = distinct(),
        )

        val material = typography.toMaterial()

        assertEquals(
            with(typography) {
                listOf(
                    displayLarge, displayMedium, displaySmall, headlineLarge, headlineMedium, headlineSmall,
                    titleLarge, titleMedium, titleSmall, bodyLarge, bodyMedium, bodySmall,
                    labelLarge, labelMedium, labelSmall,
                )
            },
            with(material) {
                listOf(
                    displayLarge, displayMedium, displaySmall, headlineLarge, headlineMedium, headlineSmall,
                    titleLarge, titleMedium, titleSmall, bodyLarge, bodyMedium, bodySmall,
                    labelLarge, labelMedium, labelSmall,
                )
            },
        )
    }

    @Test
    fun everyCornerTokenReachesItsMaterialShape() {
        var next = 0
        fun distinct() = RoundedCornerShape((++next).dp)
        val shapes = AppShapes(
            small = distinct(),
            medium = distinct(),
            large = distinct(),
            largeIncreased = distinct(),
            extraLarge = distinct(),
            extraLargeIncreased = distinct(),
            full = distinct(),
        )

        val material = shapes.toMaterial()

        assertEquals(
            with(shapes) { listOf(small, medium, large, largeIncreased, extraLarge, extraLargeIncreased) },
            with(material) { listOf(small, medium, large, largeIncreased, extraLarge, extraLargeIncreased) },
        )
    }
}
