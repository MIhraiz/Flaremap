package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val COPY = "copy"
private val English = AppCopyButtonLabels(copy = "Copy", copied = "Copied", failed = "Couldn't copy")
private val Arabic = AppCopyButtonLabels(copy = "نسخ", copied = "تم النسخ", failed = "تعذّر النسخ")
private val Short = AppCopyButtonLabels(copy = "A", copied = "B", failed = "C")

/** The crash record's "Copy" (`HANDOFF-21.md` section 3.5; `DESIGN_SYSTEM.md` section 6.1, the "Copy" row). */
class CopyButtonTest {
    @Test
    fun itKeepsOneWidthForAllThreeLabelsInBothLanguagesAndBothDensities() {
        for (density in AppDensity.entries) {
            for ((labels, direction) in listOf(English to LayoutDirection.Ltr, Arabic to LayoutDirection.Rtl)) {
                runComposeUiTest {
                    var state by mutableStateOf(AppCopyState.Ready)
                    setContent {
                        Themed(language = direction.language, appDensity = density) {
                            AppCopyButton(labels, state, onClick = {}, modifier = Modifier.testTag(COPY))
                        }
                    }
                    val widths = AppCopyState.entries.map {
                        state = it
                        waitForIdle()
                        onNodeWithTag(COPY).getBoundsInRoot().width
                    }

                    assertEquals(1, widths.toSet().size, "$density, $direction: $widths")
                }
            }
        }
    }

    @Test
    fun itIs56HighAndAtLeast96WideByDefaultAnd40And84AtCompact() {
        val expected = mapOf(AppDensity.Default to (56.dp to 96.dp), AppDensity.Compact to (40.dp to 84.dp))
        for ((density, size) in expected) {
            runComposeUiTest {
                setContent {
                    Themed(appDensity = density) {
                        AppCopyButton(Short, AppCopyState.Ready, onClick = {}, modifier = Modifier.testTag(COPY))
                    }
                }
                val bounds = onNodeWithTag(COPY).getBoundsInRoot()

                assertEquals(size.first, bounds.height, "$density: the height")
                assertEquals(size.second, bounds.width, "$density: the minimum width")
            }
        }
    }

    @Test
    fun aLongLabelWidensItPastTheMinimum() = runComposeUiTest {
        setContent { Themed { AppCopyButton(English, AppCopyState.Ready, onClick = {}, Modifier.testTag(COPY)) } }

        val width: Dp = onNodeWithTag(COPY).getBoundsInRoot().width
        assertTrue(width > 96.dp, "fits \"Couldn't copy\": $width")
    }

    @Test
    fun itIsOnePoliteButtonReadAsItsCurrentLabelThatClicks() = runComposeUiTest {
        var clicks = 0
        var state by mutableStateOf(AppCopyState.Ready)
        setContent { Themed { AppCopyButton(English, state, onClick = { clicks++ }, Modifier.testTag(COPY)) } }

        for ((shown, text) in listOf(AppCopyState.Ready to "Copy", AppCopyState.Copied to "Copied")) {
            state = shown
            waitForIdle()
            onNodeWithTag(COPY)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Text, listOf(AnnotatedString(text))))
        }
        state = AppCopyState.Failed
        waitForIdle()
        onNodeWithTag(COPY).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Text, listOf(AnnotatedString("Couldn't copy"))),
        )
        onNodeWithTag(COPY).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun itIsSurfaceContainerHighWithAnOnSurfaceLabel() = runComposeUiTest {
        setContent {
            Themed {
                Box(Modifier.background(AppTheme.colors.surfaceContainerLow)) {
                    AppCopyButton(Short, AppCopyState.Ready, onClick = {}, Modifier.testTag(COPY))
                }
            }
        }
        val pixels = onNodeWithTag(COPY).captureToImage().toPixelMap()
        val fill = pixels[pixels.width / 2, pixels.height / 6]

        val colors = AppThemeSpec.light.colors
        assertTrue(fill.isNear(colors.surfaceContainerHigh, FILL_TOLERANCE), "fill $fill")
        val label = (0 until pixels.width).sumOf { x ->
            (0 until pixels.height).count { y -> pixels[x, y].isNear(colors.onSurface, FILL_TOLERANCE) }
        }
        assertTrue(label > 0, "the label in onSurface")
    }
}
