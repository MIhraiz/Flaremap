package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

private class StatesProvider(override val parameters: Set<String>) : ThemedPreviewParameterProvider<String>()

/** UI-07: the preview pattern of ADR 0007. */
class AppPreviewTest {
    @Test
    fun thePrimaryStateGetsEveryVariantAndEachOtherStateLightAndDark() {
        val values = StatesProvider(linkedSetOf("content", "empty", "error")).values.toList()

        assertEquals(5 + 2 * 2, values.size)
        assertEquals(
            PreviewConfig.entries.map { ThemedPreviewParameter("content", it) },
            values.filter { it.value == "content" },
        )
        for (state in listOf("empty", "error")) {
            assertEquals(
                listOf(PreviewConfig.Light, PreviewConfig.Dark),
                values.filter { it.value == state }.map { it.config },
            )
        }
    }

    @Test
    fun aOneStateComponentGetsEveryVariant() {
        assertEquals(PreviewConfig.entries, PreviewConfigProvider().values.toList())
    }

    @Test
    fun eachVariantDrawsInItsThemeFontScaleAndDirection() = runComposeUiTest {
        val seen = mutableMapOf<PreviewConfig, Triple<Boolean, Float, LayoutDirection>>()
        val languages = mutableMapOf<PreviewConfig, AppLanguage>()
        val densities = mutableMapOf<PreviewConfig, AppDensity>()
        setContent {
            for (config in PreviewConfig.entries) {
                AppPreview(config) {
                    seen[config] =
                        Triple(AppTheme.isDarkTheme, LocalDensity.current.fontScale, LocalLayoutDirection.current)
                    densities[config] = AppTheme.density
                    languages[config] = LocalAppLanguage.current
                }
            }
        }
        waitForIdle()

        assertEquals(Triple(false, 1f, LayoutDirection.Ltr), seen[PreviewConfig.Light])
        assertEquals(Triple(true, 1f, LayoutDirection.Ltr), seen[PreviewConfig.Dark])
        assertEquals(Triple(false, 2f, LayoutDirection.Ltr), seen[PreviewConfig.FontScale200])
        assertEquals(Triple(false, 1f, LayoutDirection.Rtl), seen[PreviewConfig.Rtl])
        assertEquals(Triple(false, 1f, LayoutDirection.Ltr), seen[PreviewConfig.Compact])
        // Only the right-to-left variant is in Arabic, which gives it the direction (ADR 0012).
        val inArabic = PreviewConfig.entries.associateWith {
            if (it == PreviewConfig.Rtl) AppLanguage.Arabic else AppLanguage.English
        }
        assertEquals(inArabic, languages)
        // Only the Compact variant draws at Compact density.
        val expected = PreviewConfig.entries.associateWith {
            if (it == PreviewConfig.Compact) AppDensity.Compact else AppDensity.Default
        }
        assertEquals(expected, densities)
    }
}
