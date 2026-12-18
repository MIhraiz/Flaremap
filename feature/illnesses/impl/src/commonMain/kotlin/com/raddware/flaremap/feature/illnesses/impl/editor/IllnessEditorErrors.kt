package com.raddware.flaremap.feature.illnesses.impl.editor

import androidx.compose.runtime.Composable
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings

/**
 * One of the illness editor's own failures with its own message and the action that fits it (UI-16), "Try again" when
 * loading again can help and Close when it cannot. The screen puts it in its `specificErrorSlot<IllnessEditorFailure>`,
 * because the architecture tests need the slot in the screen that draws the phase (S403, S582).
 */
@Composable
internal fun IllnessEditorFailureState(failure: IllnessEditorFailure, onIntent: (IllnessEditorIntent) -> Unit) {
    val strings = currentIllnessesStrings()
    val close = ErrorStateAction(strings.close, onClick = { onIntent(IllnessEditorIntent.Back()) })
    when (failure) {
        IllnessEditorFailure.DidNotLoad -> ErrorState(
            message = strings.editor.illnessDidNotLoad,
            action = ErrorStateAction(
                strings.tryAgain,
                onClick = { onIntent(IllnessEditorIntent.Load) },
                icon = AppIcons.Retry,
            ),
        )

        IllnessEditorFailure.Removed -> ErrorState(message = strings.illnessRemoved, action = close)

        IllnessEditorFailure.TemplateGone -> ErrorState(message = strings.editor.templateGone, action = close)
    }
}
