package com.raddware.flaremap.feature.illnesses.impl.editor

import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.navigation.EditorDraft
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the editor's State says a back would do, and so what it tells the app it would lose. */
class IllnessEditorStateTest {
    /** MVI-11: a write is never abandoned unseen, so a back waits while one runs, whatever the form holds. */
    @Test
    fun aBackWaitsWhileAWriteRuns() {
        for (work in IllnessEditorWork.entries) {
            for (archived in listOf(false, true)) {
                val state = IllnessEditorState(phase = ScreenPhase.Content(), archived = archived, work = work)
                assertEquals(IllnessEditorBack.Wait, state.backAction(pendingInput = true))
                assertEquals(IllnessEditorBack.Wait, state.backAction(pendingInput = false))
            }
        }
    }

    /** The answer to the app is the answer to a back, with the typing State was told of (S999). */
    @Test
    fun whatItHasToLoseIsWhatItsBackWouldDo() {
        val content = IllnessEditorState(phase = ScreenPhase.Content())
        assertEquals(EditorDraft.Unchanged, content.draft)
        assertEquals(EditorDraft.Changed, content.copy(hasPendingInput = true).draft)
        assertEquals(EditorDraft.Changed, content.copy(form = IllnessForm(name = "Hives")).draft)
        for (work in IllnessEditorWork.entries) {
            assertEquals(EditorDraft.Saving, content.copy(work = work, hasPendingInput = true).draft)
        }
        val done = content.copy(form = IllnessForm(name = "Hives"), hasPendingInput = true, hasLeft = true)
        assertEquals(EditorDraft.Unchanged, done.draft)
    }
}
