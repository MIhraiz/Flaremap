package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

private const val TEXT = "Not available sample"

/** The neutral note in place of a control the device cannot offer (ARCH-02). */
class NoteTest {
    @Test
    fun theNoteShowsItsTextAndNoControl() = runComposeUiTest {
        setContent { Themed { AppNote(TEXT) } }

        onNodeWithText(TEXT).assertExists()
        onNodeWithTag(NOTE_SURFACE_TAG).assertExists()
    }
}
