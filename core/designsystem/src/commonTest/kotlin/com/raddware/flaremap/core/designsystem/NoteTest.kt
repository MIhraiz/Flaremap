package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val TEXT = "Not available sample"

/** The neutral note in place of a control the device cannot offer (ARCH-02). */
class NoteTest {
    @Test
    fun theNoteShowsItsTextAndNoControl() = runComposeUiTest {
        setContent { Themed { AppNote(TEXT) } }

        onNodeWithText(TEXT).assertExists()
        onNodeWithTag(NOTE_SURFACE_TAG).assertExists().assert(isSilent)
        onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    /** A note with an action comes while the screen is open, so it is announced (A11Y-03). */
    @Test
    fun aNoteWithAnActionHasItsButtonAndIsAnnounced() = runComposeUiTest {
        var clicks = 0
        setContent { Themed { AppNote(TEXT, action = AppNoteAction("Again sample", AppIcons.Retry) { clicks++ }) } }

        onNodeWithText("Again sample").performClick()

        assertEquals(1, clicks)
        onNodeWithTag(NOTE_SURFACE_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    private val isSilent = SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion)
}
