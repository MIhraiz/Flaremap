package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val ROW = "row"
private const val NAME = "Sam"
private const val LINE = "A short line"
private val Identity = AppIdentity(NAME, LightAccents.rose, AppIdentityShape.Arch)
private val Tagged = Modifier.testTag(ROW).width(320.dp)

/** A11Y-01, A11Y-03, A11Y-04, UI-05 and UI-15 for the list row led by an avatar (`DESIGN_SYSTEM.md` section 11). */
class AvatarListRowTest {
    @Test
    fun theRowIsOneButtonReadAsTheNameThenTheLineThatClicks() = runComposeUiTest {
        var clicks = 0
        setContent { OnSurface { AvatarAppListRow(Identity, onClick = { clicks++ }, Tagged, line = LINE) } }

        onNodeWithTag(ROW)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(readAs(NAME, LINE))
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun theAvatarIsTheIdentitysAccentAndInitialAndIsNotRead() = runComposeUiTest {
        setContent { OnSurface { AvatarAppListRow(Identity, onClick = {}, Tagged) } }

        val pixels = onNodeWithTag(AVATAR_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
        val fill = pixels[pixels.width / 2, pixels.height * 17 / 20]
        assertTrue(fill.isNear(Identity.accent.container, FILL_TOLERANCE), "the accent container: $fill")
        onNodeWithText("S").assertDoesNotExist()
        onNodeWithTag(LETTER_MARK_TAG, useUnmergedTree = true).assertDoesNotExist()
        onNodeWithTag(ROW).assert(readAs(NAME))
    }

    @Test
    fun theRowIs64dpWithA40dpAvatarAndAtCompact44dpWithA28dpAvatar() {
        val expected = mapOf(AppDensity.Default to (64.dp to 40.dp), AppDensity.Compact to (44.dp to 28.dp))
        for ((appDensity, sizes) in expected) {
            runComposeUiTest {
                setContent { OnSurface(appDensity = appDensity) { AvatarAppListRow(Identity, {}, Tagged) } }

                assertEquals(sizes.first, onNodeWithTag(ROW).getBoundsInRoot().height, "$appDensity row")
                val avatar = onNodeWithTag(AVATAR_TAG, useUnmergedTree = true).getBoundsInRoot()
                assertEquals(sizes.second, avatar.width, "$appDensity avatar")
            }
        }
    }

    @Test
    fun theAvatarNameAndForwardIconSitAt16dpSpacingInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent { OnSurface(direction) { AvatarAppListRow(Identity, {}, Tagged, line = LINE) } }
                val row = onNodeWithTag(ROW).getBoundsInRoot()
                val avatar = onNodeWithTag(AVATAR_TAG, useUnmergedTree = true).getBoundsInRoot()
                val name = onNodeWithText(NAME, useUnmergedTree = true).getBoundsInRoot()
                val forward = onNodeWithTag(FORWARD_TAG, useUnmergedTree = true).getBoundsInRoot()

                assertEquals(16.dp, fromStart(row, avatar, direction), "$direction: the avatar's start")
                assertEquals(72.dp, fromStart(row, name, direction), "$direction: the name's start")
                assertEquals(16.dp, fromEnd(row, forward, direction), "$direction: the forward icon's end")
            }
        }
    }

    @Test
    fun aSelectedRowIsReadAsSelectedAndKeepsTheAvatarsAccent() = runComposeUiTest {
        setContent {
            OnSurface {
                Column {
                    AvatarAppListRow(Identity, {}, Modifier.testTag("on"), selected = true)
                    AvatarAppListRow(Identity, {}, Modifier.testTag("off"))
                }
            }
        }

        onNodeWithTag("on").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        onNodeWithTag("off").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
    }

    /** On the selected row's pill the avatar keeps its accent container, so a neutral or tinted mark fails. */
    @Test
    fun theAvatarInASelectedRowKeepsItsAccentContainer() = runComposeUiTest {
        setContent { OnSurface { AvatarAppListRow(Identity, {}, Tagged, selected = true) } }
        waitForIdle()

        val pixels = onNodeWithTag(AVATAR_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
        val fill = pixels[pixels.width / 2, pixels.height * 17 / 20]
        assertTrue(fill.isNear(Identity.accent.container, FILL_TOLERANCE), "the accent container: $fill")
    }

    @Test
    fun theRowGrowsWithItsTextAtTwiceTheFontSize() = runComposeUiTest {
        setContent {
            Themed(fontScale = 2f) {
                val long = Identity.copy(name = LONG_LABEL)
                AvatarAppListRow(long, {}, Modifier.testTag(ROW).width(200.dp), line = LONG_LABEL)
            }
        }

        assertTrue(onNodeWithTag(ROW).getBoundsInRoot().height > 64.dp)
        assertEquals(40.dp, onNodeWithTag(AVATAR_TAG, useUnmergedTree = true).getBoundsInRoot().width)
    }

    @Test
    fun aTapOnTheAvatarOpensTheRow() = runComposeUiTest {
        var clicks = 0
        setContent { OnSurface { AvatarAppListRow(Identity, onClick = { clicks++ }, Tagged) } }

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
