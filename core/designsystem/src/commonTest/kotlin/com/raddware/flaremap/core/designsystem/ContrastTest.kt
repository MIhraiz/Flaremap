package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val TEXT = 4.5f
private const val LARGE_TEXT_OR_GRAPHIC = 3f

/** WCAG contrast ratio of two opaque colours. */
private fun contrast(a: Color, b: Color): Float {
    val lighter = max(a.luminance(), b.luminance())
    val darker = min(a.luminance(), b.luminance())
    return (lighter + 0.05f) / (darker + 0.05f)
}

private class TokenPair(val name: String, val foreground: Color, val background: Color, val minimum: Float)

/**
 * A11Y-02 over the token pairs of `DESIGN_SYSTEM.md` sections 3.2 to 3.7, read from the theme's own
 * tokens in both themes.
 */
class ContrastTest {
    private val palettes = mapOf("light" to AppThemeSpec.light, "dark" to AppThemeSpec.dark)

    @Test
    fun everyTokenPairMeetsItsMinimum() {
        val failures = palettes.flatMap { (theme, palette) ->
            (pairs(palette) + logo(theme, palette))
                .map { it to contrast(it.foreground, it.background) }
                .filter { (pair, ratio) -> ratio < pair.minimum }
                .map { (pair, ratio) -> "$theme ${pair.name}: $ratio, needs ${pair.minimum}" }
        }

        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    @Test
    fun theSeverityFillsThatNeedAStrokeOnACardAreTheOnesTheDesignSystemNames() {
        val needStroke = palettes.mapValues { (_, palette) ->
            (SEVERITY_MIN..SEVERITY_MAX).filter { value ->
                contrast(palette.severity.fill(value), palette.colors.surfaceContainer) < LARGE_TEXT_OR_GRAPHIC
            }
        }

        assertEquals(mapOf("light" to (0..5).toList(), "dark" to (0..2).toList()), needStroke)
    }

    /**
     * The full-colour logo (brand plan section 4, item 3): its lens is `primary` and its star the brand's own colour,
     * and both are graphics, so 3:1, on the three surfaces it is allowed on.
     */
    private fun logo(theme: String, palette: AppPalette): List<TokenPair> {
        val star = if (theme == "dark") DarkStar else LightStar
        val c = palette.colors
        return mapOf(
            "surface" to c.surface,
            "surfaceContainerLow" to c.surfaceContainerLow,
            "surfaceContainer" to c.surfaceContainer,
        ).flatMap { (tier, background) ->
            listOf(
                TokenPair("logo lens on $tier", c.primary, background, LARGE_TEXT_OR_GRAPHIC),
                TokenPair("logo star on $tier", star, background, LARGE_TEXT_OR_GRAPHIC),
            )
        }
    }

    private fun pairs(palette: AppPalette): List<TokenPair> = with(palette.colors) {
        onColours(this) + fixed(this) + onSurfaceTiers(this) + keyColours(this) + toast(this) + tracks(this)
    } + severityAndSleep(palette) + accents(palette)

    /** The Today ring's and the bars' fills on their track, `outlineVariant`. */
    private fun tracks(c: AppColors) = listOf(
        TokenPair("primary on the outlineVariant track", c.primary, c.outlineVariant, LARGE_TEXT_OR_GRAPHIC),
        TokenPair("secondary on the outlineVariant track", c.secondary, c.outlineVariant, LARGE_TEXT_OR_GRAPHIC),
    )

    private fun onColours(c: AppColors) = listOf(
        TokenPair("onPrimary on primary", c.onPrimary, c.primary, TEXT),
        TokenPair("onPrimaryContainer on primaryContainer", c.onPrimaryContainer, c.primaryContainer, TEXT),
        TokenPair(
            "onPrimaryContainer letter on the selected row's circle",
            c.onPrimaryContainer,
            c.onPrimaryContainer.copy(alpha = SELECTED_MARK_ALPHA).compositeOver(c.primaryContainer),
            TEXT,
        ),
        TokenPair("onSecondary on secondary", c.onSecondary, c.secondary, TEXT),
        TokenPair("onSecondaryContainer on secondaryContainer", c.onSecondaryContainer, c.secondaryContainer, TEXT),
        TokenPair("onTertiary on tertiary", c.onTertiary, c.tertiary, TEXT),
        TokenPair("onTertiaryContainer on tertiaryContainer", c.onTertiaryContainer, c.tertiaryContainer, TEXT),
        TokenPair("onError on error", c.onError, c.error, TEXT),
        TokenPair("onErrorContainer on errorContainer", c.onErrorContainer, c.errorContainer, TEXT),
        TokenPair("onBackground on background", c.onBackground, c.background, TEXT),
        TokenPair("inverseOnSurface on inverseSurface", c.inverseOnSurface, c.inverseSurface, TEXT),
    )

    private fun fixed(c: AppColors): List<TokenPair> {
        val texts = mapOf(
            "primary" to listOf(c.onPrimaryFixed, c.onPrimaryFixedVariant),
            "secondary" to listOf(c.onSecondaryFixed, c.onSecondaryFixedVariant),
            "tertiary" to listOf(c.onTertiaryFixed, c.onTertiaryFixedVariant),
        )
        val backgrounds = mapOf(
            "primary" to listOf(c.primaryFixed, c.primaryFixedDim),
            "secondary" to listOf(c.secondaryFixed, c.secondaryFixedDim),
            "tertiary" to listOf(c.tertiaryFixed, c.tertiaryFixedDim),
        )
        return backgrounds.flatMap { (role, fills) ->
            fills.flatMap { fill ->
                texts.getValue(role).map { text -> TokenPair("$role fixed on-colour", text, fill, TEXT) }
            }
        }
    }

    private fun onSurfaceTiers(c: AppColors): List<TokenPair> = tiers(c).flatMap { (tier, background) ->
        listOf(
            TokenPair("onSurface on $tier", c.onSurface, background, TEXT),
            TokenPair("onSurfaceVariant on $tier", c.onSurfaceVariant, background, TEXT),
            TokenPair("outline on $tier", c.outline, background, LARGE_TEXT_OR_GRAPHIC),
        )
    }

    private fun keyColours(c: AppColors): List<TokenPair> =
        mapOf("primary" to c.primary, "secondary" to c.secondary, "tertiary" to c.tertiary, "error" to c.error)
            .map { (name, colour) -> TokenPair("$name as text on surface", colour, c.surface, TEXT) } +
            // Today and "Now" in the date-and-time picker, whose dialog is `surfaceContainerLow`.
            TokenPair("primary as text on surfaceContainerLow", c.primary, c.surfaceContainerLow, TEXT)

    /**
     * The toast (17-b1, 21-n7; S20): each border colour is a boundary on `surface` and, as the kind's
     * icon, a graphic on its own container, both 3:1; the neutral kinds' action is `primary` text on their container.
     */
    private fun toast(c: AppColors): List<TokenPair> {
        val borders = mapOf(
            "primary" to (c.primary to c.primaryContainer),
            "secondary" to (c.secondary to c.secondaryContainer),
            "error" to (c.error to c.errorContainer),
            "outline" to (c.outline to c.surfaceContainerHighest),
        )
        return borders.flatMap { (name, colours) ->
            listOf(
                TokenPair("toast border $name on surface", colours.first, c.surface, LARGE_TEXT_OR_GRAPHIC),
                TokenPair("toast icon $name on its container", colours.first, colours.second, LARGE_TEXT_OR_GRAPHIC),
            )
        } + TokenPair("toast action primary on surfaceContainerHighest", c.primary, c.surfaceContainerHighest, TEXT)
    }

    private fun severityAndSleep(palette: AppPalette): List<TokenPair> {
        val numbers = (SEVERITY_MIN..SEVERITY_MAX).map { value ->
            val severity = palette.severity
            TokenPair("severity $value number", severity.onFill(value), severity.fill(value), LARGE_TEXT_OR_GRAPHIC)
        }
        val strokes = holders(palette.colors).flatMap { (holder, background) ->
            listOf(
                TokenPair("severity stroke on $holder", palette.severity.stroke, background, LARGE_TEXT_OR_GRAPHIC),
                TokenPair("sleep stroke on $holder", palette.sleep.stroke, background, LARGE_TEXT_OR_GRAPHIC),
            )
        }
        val surface = palette.colors.surface
        val unlitMoon = TokenPair("sleep stroke on unlit moon", palette.sleep.stroke, surface, LARGE_TEXT_OR_GRAPHIC)
        return numbers + strokes + unlitMoon
    }

    /** Section 3.6: every accent passes 3:1 on every surface tier. */
    private fun accents(palette: AppPalette): List<TokenPair> = palette.accents.all.flatMapIndexed { index, accent ->
        val graphics = tiers(palette.colors).map { (tier, background) ->
            TokenPair("accent $index on $tier", accent.color, background, LARGE_TEXT_OR_GRAPHIC)
        }
        graphics + TokenPair("accent $index container text", accent.onContainer, accent.container, TEXT)
    }

    /** Every surface tier of section 3.1. */
    private fun tiers(c: AppColors) = mapOf(
        "surface" to c.surface,
        "surfaceDim" to c.surfaceDim,
        "surfaceBright" to c.surfaceBright,
        "surfaceContainerLowest" to c.surfaceContainerLowest,
        "surfaceContainerLow" to c.surfaceContainerLow,
        "surfaceContainer" to c.surfaceContainer,
        "surfaceContainerHigh" to c.surfaceContainerHigh,
        "surfaceContainerHighest" to c.surfaceContainerHighest,
    )

    /** Cards and sheets (section 3.2). */
    private fun holders(c: AppColors) =
        mapOf("surfaceContainer" to c.surfaceContainer, "surfaceContainerLow" to c.surfaceContainerLow)
}
