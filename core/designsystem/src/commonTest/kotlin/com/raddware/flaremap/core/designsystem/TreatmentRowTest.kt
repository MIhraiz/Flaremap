package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val ROW = "row"
private const val NAME = "Balm"
private const val LINE = "Cream · 8:00"
private const val SPOKEN = "Cream, 8 in the morning"
private const val ACTIVE = "Active"
private const val NOT_LINKED = "Not linked"

private val TEXT = AppTreatmentRowText(name = NAME, line = LINE, status = ACTIVE)
private val LINKS = listOf(
    AppIdentity("Eczema", AccentColors(Color.Red, Color.Red, Color.White), AppIdentityShape.Arch),
    AppIdentity("Migraine", AccentColors(Color.Blue, Color.Blue, Color.White), AppIdentityShape.Pill),
)
private val PLAIN = AppTreatmentRowContent(AppIcons.Cream, TEXT)
private val IsButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

@OptIn(ExperimentalTestApi::class)
class TreatmentRowTest {
    @Test
    fun theRowIsOneButtonReadingItsNameLineStatusAndIllnesses() = runComposeUiTest {
        var clicks = 0
        setContent {
            Themed { AppTreatmentRow(PLAIN.copy(links = LINKS), onClick = { clicks++ }, Modifier.testTag(ROW)) }
        }

        onAllNodes(hasClickAction()).assertCountEquals(1)
        onNodeWithTag(ROW).assert(IsButton).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
        // In the order a screen reader speaks them.
        val spoken = onNodeWithTag(ROW).fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }
        assertEquals(listOf(NAME, LINE, ACTIVE, "Eczema", "Migraine"), spoken)
        onNodeWithText("Migraine", useUnmergedTree = true).performClick()
        waitForIdle()
        assertEquals(1, clicks)
    }

    @Test
    fun aSpokenLineIsReadInPlaceOfTheDrawnOne() = runComposeUiTest {
        setContent {
            Themed { AppTreatmentRow(PLAIN.copy(text = TEXT.copy(spokenLine = SPOKEN)), {}, Modifier.testTag(ROW)) }
        }

        onNodeWithTag(ROW).assert(hasText(SPOKEN))
        onAllNodesWithText(LINE).assertCountEquals(0)
    }

    @Test
    fun theIllnessesHaveAMarkEachAndTheNotLinkedLineStandsOnlyForNone() = runComposeUiTest {
        var content by mutableStateOf(PLAIN.copy(text = TEXT.copy(noLinks = NOT_LINKED), links = LINKS))
        setContent { Themed { AppTreatmentRow(content, onClick = {}) } }

        onAllNodesWithTag(TREATMENT_MARK_TAG, useUnmergedTree = true).assertCountEquals(LINKS.size)
        onAllNodesWithText(NOT_LINKED, useUnmergedTree = true).assertCountEquals(0)

        content = content.copy(links = emptyList())
        waitForIdle()
        onAllNodesWithTag(TREATMENT_MARK_TAG, useUnmergedTree = true).assertCountEquals(0)
        onNodeWithText(NOT_LINKED, useUnmergedTree = true).assertExists()

        content = content.copy(text = TEXT)
        waitForIdle()
        onAllNodesWithText(NOT_LINKED, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun theRowIsSurfaceContainerWithASurfaceDiscAndSelectedItIsPrimaryContainer() = runComposeUiTest {
        var selected by mutableStateOf(false)
        var container = Color.Unspecified
        var open = Color.Unspecified
        var surface = Color.Unspecified
        var onOpen = Color.Unspecified
        setContent {
            Themed {
                container = AppTheme.colors.surfaceContainer
                open = AppTheme.colors.primaryContainer
                surface = AppTheme.colors.surface
                onOpen = AppTheme.colors.onPrimaryContainer
                AppTreatmentRow(PLAIN, onClick = {}, Modifier.testTag(ROW), selected = selected)
            }
        }

        // Inside the row's side padding, halfway down; and in the disc, above its icon.
        assertNear(container, pixel(ROW, 0.01f, 0.5f), "the row")
        assertNear(surface, pixel(TREATMENT_DISC_TAG, 0.5f, 0.08f), "the disc")

        selected = true
        waitForIdle()
        onNodeWithTag(ROW).assertIsSelected()
        assertNear(open, pixel(ROW, 0.01f, 0.5f), "the open row")
        val tinted = onOpen.copy(alpha = SELECTED_MARK_ALPHA).compositeOver(open)
        assertNear(tinted, pixel(TREATMENT_DISC_TAG, 0.5f, 0.08f), "the open row's disc")
    }

    @Test
    fun theDotIsPrimaryWhileActiveAndQuietOnceStopped() = runComposeUiTest {
        var stopped by mutableStateOf(false)
        var primary = Color.Unspecified
        var quiet = Color.Unspecified
        setContent {
            Themed {
                primary = AppTheme.colors.primary
                quiet = AppTheme.colors.onSurfaceVariant
                AppTreatmentRow(PLAIN.copy(stopped = stopped), onClick = {})
            }
        }

        assertNear(primary, pixel(TREATMENT_DOT_TAG, 0.5f, 0.5f), "an active dot")
        stopped = true
        waitForIdle()
        assertNear(quiet, pixel(TREATMENT_DOT_TAG, 0.5f, 0.5f), "a stopped dot")
    }

    @Test
    fun itsHeightAndDiscFollowTheDensity() = runComposeUiTest {
        var appDensity by mutableStateOf(AppDensity.Default)
        setContent {
            Themed(appDensity = appDensity) { AppTreatmentRow(PLAIN, onClick = {}, Modifier.testTag(ROW)) }
        }

        for ((profile, minHeight, disc) in listOf(
            Triple(AppDensity.Default, 72.dp, 40.dp),
            Triple(AppDensity.Compact, 56.dp, 28.dp),
        )) {
            appDensity = profile
            waitForIdle()
            val row = onNodeWithTag(ROW).getUnclippedBoundsInRoot()
            assertTrue(row.height >= minHeight, "$profile: ${row.height}")
            val drawn = onNodeWithTag(TREATMENT_DISC_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertEquals(disc, drawn.width, "$profile")
        }
    }

    @Test
    fun atTwiceTheFontSizeItGrowsAndNothingIsCut() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) {
                val content = PLAIN.copy(text = TEXT.copy(name = LONG_LABEL), links = LINKS)
                AppTreatmentRow(content, onClick = {}, Modifier.width(320.dp).testTag(ROW))
            }
        }
        val before = onNodeWithTag(ROW).getUnclippedBoundsInRoot()

        scale = 2f
        waitForIdle()

        val after = onNodeWithTag(ROW).getUnclippedBoundsInRoot()
        val last = onNodeWithText("Migraine", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(after.height > before.height, "it did not grow: ${after.height}")
        assertTrue(last.bottom <= after.bottom, "the last illness is below the row")
    }

    @Test
    fun theDiscIsAtTheStartAndTheArrowAtTheEndInBothDirections() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            Themed(language = direction.language) { AppTreatmentRow(PLAIN, onClick = {}, Modifier.testTag(ROW)) }
        }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val row = onNodeWithTag(ROW).getUnclippedBoundsInRoot()
            val disc = onNodeWithTag(TREATMENT_DISC_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()
            val arrow = onNodeWithTag(TREATMENT_FORWARD_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()
            val discLeads = if (way == LayoutDirection.Ltr) disc.left < arrow.left else disc.left > arrow.left
            assertTrue(discLeads, "$way: the disc leads")
            val fromStart = if (way == LayoutDirection.Ltr) disc.left - row.left else row.right - disc.right
            assertEquals(16.dp, fromStart, "$way: the disc's inset")
        }
    }

    /** The colour at the given shares of the width and height of the node tagged [tag]. */
    private fun ComposeUiTest.pixel(tag: String, across: Float, down: Float): Color {
        val pixels = onNodeWithTag(tag, useUnmergedTree = true).captureToImage().toPixelMap()
        return pixels[(pixels.width * across).toInt(), (pixels.height * down).toInt()]
    }

    private fun assertNear(expected: Color, actual: Color, what: String) =
        assertTrue(actual.isNear(expected, FILL_TOLERANCE), "$what is $actual, not $expected")
}
