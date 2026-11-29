package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals

private class StatesProvider(override val parameters: Set<String>) : ThemedPreviewParameterProvider<String>()

/** UI-07: the preview pattern of ADR 0007. */
class AppPreviewTest {
    @Test
    fun thePrimaryStateGetsEveryVariantAndEachOtherStateLightAndDark() {
        val values = StatesProvider(linkedSetOf("content", "empty", "error")).values.toList()

        assertEquals(4 + 2 * 2, values.size)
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
        setContent {
            for (config in PreviewConfig.entries) {
                AppPreview(config) {
                    seen[config] =
                        Triple(AppTheme.isDarkTheme, LocalDensity.current.fontScale, LocalLayoutDirection.current)
                }
            }
        }
        waitForIdle()

        assertEquals(Triple(false, 1f, LayoutDirection.Ltr), seen[PreviewConfig.Light])
        assertEquals(Triple(true, 1f, LayoutDirection.Ltr), seen[PreviewConfig.Dark])
        assertEquals(Triple(false, 2f, LayoutDirection.Ltr), seen[PreviewConfig.FontScale200])
        assertEquals(Triple(false, 1f, LayoutDirection.Rtl), seen[PreviewConfig.Rtl])
    }
}
