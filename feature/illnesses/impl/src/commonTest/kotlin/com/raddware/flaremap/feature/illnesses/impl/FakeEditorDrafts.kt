package com.raddware.flaremap.feature.illnesses.impl

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.navigation.EditorDraft
import com.raddware.flaremap.core.navigation.EditorDrafts

/** The one registered editor, if any. */
internal class FakeEditorDrafts : EditorDrafts {
    var route: NavKey? = null
    private var draft: (() -> EditorDraft)? = null

    fun now(): EditorDraft? = draft?.invoke()

    override fun register(route: NavKey, draft: () -> EditorDraft): AutoCloseable {
        this.route = route
        this.draft = draft
        return AutoCloseable {
            this.route = null
            this.draft = null
        }
    }
}
