package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val ROW = "row"
private const val NAME = "Sam"
private const val LOGGED = "Logged today"
private const val NOT_YET = "Not yet today"
private val Identity = AppIdentity(NAME, LightAccents.rose, AppIdentityShape.Square)
private val Logged = AppPersonStatus(AppPersonToday.Logged, LOGGED)
private val NotYet = AppPersonStatus(AppPersonToday.NotYet, NOT_YET)
private val Tagged = Modifier.testTag(ROW).width(320.dp)
private val Light = AppThemeSpec.light.colors
private const val RING_TEST_DENSITY = 4f
private const val RING_TOLERANCE_DP = 0.5f

/** A11Y-01, A11Y-03, A11Y-04, UI-05 and UI-15 for the person switcher's row (`DESIGN_SYSTEM.md` section 11; S730). */
class PersonSwitchRowTest {
    @Test
    fun theActiveRowIsOneButtonReadAsTheNameTheStatusAndSelected() = runComposeUiTest {
        var clicks = 0
        setContent { OnSurface { AppPersonSwitchRow(Identity, Logged, active = true, { clicks++ }, Tagged) } }

        onNodeWithTag(ROW)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(readAs(NAME, LOGGED))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
            .performClick()
        assertEquals(1, clicks)
        onNodeWithText("S").assertDoesNotExist()
    }

    @Test
    fun anotherPersonsRowHasNoSelectedStateNoCheckAndNoRing() = runComposeUiTest {
        setContent { OnSurface { AppPersonSwitchRow(Identity, NotYet, active = false, {}, Tagged) } }

        onNodeWithTag(ROW)
            .assert(readAs(NAME, NOT_YET))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
        onNodeWithTag(ACTIVE_CHECK_TAG, useUnmergedTree = true).assertDoesNotExist()
        onNodeWithTag(PERSON_RING_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    /** The active person is marked by a ring and a check as well as the tint, so not by colour alone (A11Y-04). */
    @Test
    fun theActivePersonHasAPrimaryRingAroundTheAvatarAndAPrimaryCheck() = runComposeUiTest {
        setContent { OnSurface { AppPersonSwitchRow(Identity, Logged, active = true, {}, Tagged) } }
        waitForIdle()

        val ring = onNodeWithTag(PERSON_RING_TAG, useUnmergedTree = true)
        val box = ring.getBoundsInRoot()
        val avatar = onNodeWithTag(AVATAR_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertEquals(4.dp, avatar.left - box.left, "the ring and its gap")
        val pixels = ring.captureToImage().toPixelMap()
        val middle = pixels.height / 2
        assertTrue(pixels[1, middle].isNear(Light.primary, EDGE_TOLERANCE), "the ring: ${pixels[1, middle]}")
        val gap = pixels[3, middle]
        assertTrue(!gap.isNear(Light.primary, EDGE_TOLERANCE), "the gap is not the ring: $gap")
        val check = onNodeWithTag(ACTIVE_CHECK_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
        assertTrue(check.anyNear(Light.primary), "the check is primary")
    }

    /**
     * On every identity shape the ring is 3dp wide and 1dp outside the avatar's own outline, measured across a straight
     * side: at mid-height from the start for the square, arch and pill, and along the diagonal for the diamond, whose
     * sides are at 45 degrees. Drawn at four pixels a dp so a dp is measurable.
     */
    @Test
    fun onEveryShapeTheRingIsThreeDpWideAndOneDpOutsideTheAvatar() {
        for (shape in AppIdentityShape.entries) {
            runComposeUiTest {
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(RING_TEST_DENSITY)) {
                        OnSurface { AppPersonSwitchRow(Identity.copy(shape = shape), Logged, true, {}, Tagged) }
                    }
                }
                waitForIdle()

                val pixels = onNodeWithTag(PERSON_RING_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
                val diagonal = shape == AppIdentityShape.Diamond
                val line = (0 until pixels.width / 2).map { i ->
                    if (diagonal) pixels[i, i] else pixels[i, pixels.height / 2]
                }
                val step = if (diagonal) sqrt(2f) else 1f
                val ringStart = line.indexOfFirst { it.isNear(Light.primary, EDGE_TOLERANCE) }
                val ringEnd =
                    ringStart + line.drop(ringStart).indexOfFirst { !it.isNear(Light.primary, EDGE_TOLERANCE) }
                val avatar = line.indexOfFirst { it.isNear(Identity.accent.color, EDGE_TOLERANCE) }
                assertTrue(ringStart >= 0 && avatar > ringEnd, "$shape: ring $ringStart..$ringEnd, avatar $avatar")
                val width = (ringEnd - ringStart) * step / RING_TEST_DENSITY
                val gap = (avatar - ringEnd) * step / RING_TEST_DENSITY
                assertTrue(abs(width - 3f) <= RING_TOLERANCE_DP, "$shape: the ring is $width dp wide")
                assertTrue(abs(gap - 1f) <= RING_TOLERANCE_DP, "$shape: the gap is $gap dp")
            }
        }
    }

    @Test
    fun theDotIsPrimaryForLoggedTodayAndOutlineForNotYet() {
        for ((status, colour) in listOf(Logged to Light.primary, NotYet to Light.outline)) {
            runComposeUiTest {
                setContent { OnSurface { AppPersonSwitchRow(Identity, status, active = false, {}, Tagged) } }
                waitForIdle()

                val dot = onNodeWithTag(STATUS_DOT_TAG, useUnmergedTree = true)
                assertEquals(8.dp, dot.getBoundsInRoot().width)
                val pixels = dot.captureToImage().toPixelMap()
                val centre = pixels[pixels.width / 2, pixels.height / 2]
                assertTrue(centre.isNear(colour, FILL_TOLERANCE), "${status.today}: $centre")
            }
        }
    }

    @Test
    fun onlyTheActiveRowIsTintedFourPercentOnSurface() {
        val tinted = Light.onSurface.copy(alpha = 0.04f).compositeOver(Light.surface)
        for ((active, colour) in listOf(true to tinted, false to Light.surface)) {
            runComposeUiTest {
                setContent { OnSurface { AppPersonSwitchRow(Identity, Logged, active, {}, Tagged) } }
                waitForIdle()

                val pixels = onNodeWithTag(ROW).captureToImage().toPixelMap()
                val fill = pixels[pixels.width * 3 / 4, 4]
                assertTrue(fill.isNear(colour, FILL_TOLERANCE), "active $active: $fill")
            }
        }
    }

    @Test
    fun theRowIs64dpWithA40dpAvatarAndAtCompact52dpWithA28dpAvatar() {
        val expected = mapOf(AppDensity.Default to (64.dp to 40.dp), AppDensity.Compact to (52.dp to 28.dp))
        for ((appDensity, sizes) in expected) {
            runComposeUiTest {
                setContent {
                    OnSurface(appDensity = appDensity) { AppPersonSwitchRow(Identity, Logged, true, {}, Tagged) }
                }

                assertEquals(sizes.first, onNodeWithTag(ROW).getBoundsInRoot().height, "$appDensity row")
                val avatar = onNodeWithTag(AVATAR_TAG, useUnmergedTree = true).getBoundsInRoot()
                assertEquals(sizes.second, avatar.width, "$appDensity avatar")
                val ring = onNodeWithTag(PERSON_RING_TAG, useUnmergedTree = true).getBoundsInRoot()
                assertEquals(sizes.second + 8.dp, ring.width, "$appDensity ring")
            }
        }
    }

    /** Active and other rows line up: the ring's room is kept when there is no ring. */
    @Test
    fun theAvatarNameAndCheckSitAtTheirPlacesInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent {
                    OnSurface(direction) {
                        Column {
                            AppPersonSwitchRow(Identity, Logged, true, {}, Modifier.testTag("on").width(320.dp))
                            AppPersonSwitchRow(Identity.copy(name = "Noor"), NotYet, false, {}, Tagged)
                        }
                    }
                }
                val on = onNodeWithTag("on").getBoundsInRoot()
                val ring = onNodeWithTag(PERSON_RING_TAG, useUnmergedTree = true).getBoundsInRoot()
                val name = onNodeWithText(NAME, useUnmergedTree = true).getBoundsInRoot()
                val check = onNodeWithTag(ACTIVE_CHECK_TAG, useUnmergedTree = true).getBoundsInRoot()
                val off = onNodeWithTag(ROW).getBoundsInRoot()
                val other = onNodeWithText("Noor", useUnmergedTree = true).getBoundsInRoot()

                assertEquals(16.dp, fromStart(on, ring, direction), "$direction: the ring's start")
                assertEquals(80.dp, fromStart(on, name, direction), "$direction: the name's start")
                assertEquals(16.dp, fromEnd(on, check, direction), "$direction: the check's end")
                assertEquals(80.dp, fromStart(off, other, direction), "$direction: the other name's start")
            }
        }
    }

    /** With no status (the person's day did not load) there is no dot and no label, and the row keeps its height. */
    @Test
    fun withNoStatusTheRowHasNoDotNoLabelAndKeepsItsHeight() {
        for (appDensity in AppDensity.entries) {
            runComposeUiTest {
                setContent {
                    OnSurface(appDensity = appDensity) { AppPersonSwitchRow(Identity, null, false, {}, Tagged) }
                }

                onNodeWithTag(ROW).assert(readAs(NAME))
                onNodeWithTag(STATUS_DOT_TAG, useUnmergedTree = true).assertDoesNotExist()
                val expected = if (appDensity == AppDensity.Compact) 52.dp else 64.dp
                assertEquals(expected, onNodeWithTag(ROW).getBoundsInRoot().height, "$appDensity")
            }
        }
    }

    @Test
    fun theRowGrowsWithItsTextAtTwiceTheFontSizeAndTheAvatarDoesNot() = runComposeUiTest {
        setContent {
            Themed(fontScale = 2f) {
                val long = Identity.copy(name = LONG_LABEL)
                AppPersonSwitchRow(long, Logged, true, {}, Modifier.testTag(ROW).width(200.dp))
            }
        }

        assertTrue(onNodeWithTag(ROW).getBoundsInRoot().height > 64.dp)
        assertEquals(40.dp, onNodeWithTag(AVATAR_TAG, useUnmergedTree = true).getBoundsInRoot().width)
    }

    @Test
    fun aTapOnTheAvatarChoosesThePerson() = runComposeUiTest {
        var clicks = 0
        setContent { OnSurface { AppPersonSwitchRow(Identity, NotYet, false, { clicks++ }, Tagged) } }

        onNodeWithTag(AVATAR_TAG, useUnmergedTree = true).performTouchInput { click(center) }
        assertEquals(1, clicks)
    }
}

/** [content] in the light theme on its `surface`, in [direction] and at [appDensity]. */
@Composable
private fun OnSurface(
    direction: LayoutDirection = LayoutDirection.Ltr,
    appDensity: AppDensity = AppDensity.Default,
    content: @Composable () -> Unit,
) {
    Themed(language = direction.language, appDensity = appDensity) {
        Box(Modifier.background(AppTheme.colors.surface)) { content() }
    }
}

/** The merged text a screen reader reads, in order. */
private fun readAs(vararg texts: String) =
    SemanticsMatcher.expectValue(SemanticsProperties.Text, texts.map { AnnotatedString(it) })

/** Whether any pixel is near [colour], as an icon's strokes are. */
private fun PixelMap.anyNear(colour: Color): Boolean =
    (0 until width).any { x -> (0 until height).any { y -> this[x, y].isNear(colour, EDGE_TOLERANCE) } }
