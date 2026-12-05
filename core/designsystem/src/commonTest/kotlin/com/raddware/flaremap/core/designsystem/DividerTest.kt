package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val COLUMN = "column"
private const val DIVIDER = "divider"
private val ColumnWidth = 448.dp

/** The divider between two crash records (proof slice frame `proof-banner-count-details-light-desktop.png`). */
class DividerTest {
    @Test
    fun itIs1dpHighAcrossTheWholeWidthItIsGiven() = runComposeUiTest {
        setContent {
            Themed {
                Column(Modifier.testTag(COLUMN).width(ColumnWidth)) { AppDivider(Modifier.testTag(DIVIDER)) }
            }
        }
        val column = onNodeWithTag(COLUMN).getBoundsInRoot()
        val divider = onNodeWithTag(DIVIDER).getBoundsInRoot()

        assertEquals(1.dp, divider.height)
        assertEquals(column.width, divider.width, "no inset of its own")
        assertEquals(column.left, divider.left)
    }

    @Test
    fun itIsOutlineVariantInBothThemes() {
        for (dark in listOf(false, true)) {
            runComposeUiTest {
                setContent {
                    AppTheme(darkTheme = dark) {
                        Column(Modifier.width(ColumnWidth).background(AppTheme.colors.surfaceContainerLow)) {
                            AppDivider(Modifier.testTag(DIVIDER))
                        }
                    }
                }
                val expected = if (dark) AppThemeSpec.dark.colors else AppThemeSpec.light.colors
                val pixels = onNodeWithTag(DIVIDER).captureToImage().toPixelMap()

                val middle = pixels[pixels.width / 2, pixels.height / 2]
                assertTrue(middle.isNear(expected.outlineVariant, FILL_TOLERANCE), "dark $dark: $middle")
                for (x in listOf(0, pixels.width - 1)) {
                    val end = pixels[x, pixels.height / 2]
                    assertTrue(end.isNear(expected.outlineVariant, FILL_TOLERANCE), "dark $dark: drawn to x $x: $end")
                }
            }
        }
    }

    @Test
    fun screenReadersSkipIt() = runComposeUiTest {
        setContent { Themed { AppDivider(Modifier.testTag(DIVIDER)) } }

        val config = onNodeWithTag(DIVIDER).fetchSemanticsNode().config
        assertEquals(listOf("TestTag"), config.map { it.key.name }, "only the test's tag")
    }
}
