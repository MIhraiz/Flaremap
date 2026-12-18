package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val NAME = "Sam"
private const val SQUARE = "Square"
private const val DIAMOND = "Diamond"
private val Accent = LightAccents.rose
private val IsRadio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

/** A11Y-01, A11Y-03, A11Y-04 and UI-15 for the identity shape option of the picker (S545). */
class IdentityShapeOptionTest {
    private val options = listOf(AppIdentityShape.Square to SQUARE, AppIdentityShape.Diamond to DIAMOND)

    @Test
    fun anOptionIsOneRadioButtonNamedByItsLabelWithItsSelectedStateThatClicks() = runComposeUiTest {
        var chosen by mutableStateOf(AppIdentityShape.Square)
        setContent {
            Themed {
                AppRadioGroup {
                    Row {
                        for ((shape, label) in options) {
                            AppIdentityShapeOption(
                                identity = AppIdentity(NAME, Accent, shape),
                                label = label,
                                selected = chosen == shape,
                                onClick = { chosen = shape },
                            )
                        }
                    }
                }
            }
        }

        onNode(IsRadio and hasText(SQUARE)).assertIsSelected()
        onNode(IsRadio and hasText(DIAMOND)).assertIsNotSelected().assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(AppIdentityShape.Diamond, chosen)
        onNode(IsRadio and hasText(DIAMOND)).assertIsSelected()
        onNode(IsRadio and hasText(SQUARE)).assertIsNotSelected()
    }

    @Test
    fun theChosenTileHasA3dpPrimaryRingAndTheOtherHasNone() = runComposeUiTest {
        var colors: AppColors? = null
        setContent {
            Themed {
                colors = AppTheme.colors
                Row {
                    AppIdentityShapeOption(AppIdentity(NAME, Accent, AppIdentityShape.Arch), SQUARE, true, {})
                    AppIdentityShapeOption(AppIdentity(NAME, Accent, AppIdentityShape.Pill), DIAMOND, false, {})
                }
            }
        }
        val primary = colors?.primary ?: error("no theme")

        val tiles = onAllNodesWithTag(SHAPE_OPTION_TILE_TAG, useUnmergedTree = true)
        val ringed = tiles[0].captureToImage().toPixelMap()
        val plain = tiles[1].captureToImage().toPixelMap()
        assertTrue(ringed[ringed.width / 2, 1].isNear(primary, EDGE_TOLERANCE), "ring at the top")
        assertTrue(ringed[ringed.width / 2, 2].isNear(primary, EDGE_TOLERANCE), "3dp thick")
        assertFalse(plain[plain.width / 2, 1].isNear(primary, EDGE_TOLERANCE), "no ring")
    }

    @Test
    fun anOptionWithNoClickIsDisabledKeepsItsSelectionAndFadesWhole() = runComposeUiTest {
        var colors: AppColors? = null
        setContent {
            Themed {
                colors = AppTheme.colors
                AppIdentityShapeOption(AppIdentity(NAME, Accent, AppIdentityShape.Square), SQUARE, true, onClick = null)
            }
        }
        val primary = colors?.primary ?: error("no theme")

        onNode(IsRadio and hasText(SQUARE)).assertIsNotEnabled().assertIsSelected()
        val tile = onNodeWithTag(SHAPE_OPTION_TILE_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
        val ring = tile[tile.width / 2, 1].compositeOver(Color.White)
        val faded = primary.copy(alpha = DISABLED_ALPHA).compositeOver(Color.White)
        assertTrue(ring.isNear(faded, EDGE_TOLERANCE), "the ring at Material's disabled opacity: $ring")
    }

    @Test
    fun theTileIs56dpAnd40AtCompactAndHoldsTheAvatarAt40And28() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent {
            Themed(appDensity = density) {
                AppIdentityShapeOption(AppIdentity(NAME, Accent, AppIdentityShape.Square), SQUARE, false, onClick = {})
            }
        }

        assertEquals(56.dp, widthOf(SHAPE_OPTION_TILE_TAG, unmerged = true))
        assertEquals(40.dp, widthOf(AVATAR_TAG, unmerged = true))
        density = AppDensity.Compact
        waitForIdle()
        assertEquals(40.dp, widthOf(SHAPE_OPTION_TILE_TAG, unmerged = true), "Compact tile")
        assertEquals(28.dp, widthOf(AVATAR_TAG, unmerged = true), "Compact avatar")
    }

    @Test
    fun theOptionGrowsWithItsLabelAt200Percent() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) {
                AppIdentityShapeOption(
                    AppIdentity(NAME, Accent, AppIdentityShape.Square),
                    LONG_LABEL,
                    false,
                    onClick = {},
                    modifier = Modifier.width(72.dp),
                )
            }
        }
        val normal = onNode(IsRadio).getUnclippedBoundsInRoot().height()

        scale = 2f
        waitForIdle()

        assertTrue(onNode(IsRadio).getUnclippedBoundsInRoot().height() > normal, "taller at 200%")
    }

    private fun ComposeUiTest.widthOf(tag: String, unmerged: Boolean = false): Dp =
        onNodeWithTag(tag, useUnmergedTree = unmerged).getUnclippedBoundsInRoot().let { it.right - it.left }

    private fun DpRect.height(): Dp = bottom - top

    /** UI-17: the option keeps Material's press and hover indication, so it answers a press. */
    @Test
    fun anOptionShowsTheThemesIndication() = runComposeUiTest {
        var asked = 0
        val probe = object : IndicationNodeFactory {
            override fun create(interactionSource: InteractionSource): DelegatableNode {
                asked++
                return object : Modifier.Node() {}
            }

            override fun equals(other: Any?): Boolean = other === this

            override fun hashCode(): Int = 0
        }
        setContent {
            Themed {
                CompositionLocalProvider(LocalIndication provides probe) {
                    AppIdentityShapeOption(
                        AppIdentity(NAME, Accent, AppIdentityShape.Square),
                        SQUARE,
                        false,
                        onClick = {},
                    )
                }
            }
        }

        assertTrue(asked > 0, "the option asked for the indication")
    }
}
