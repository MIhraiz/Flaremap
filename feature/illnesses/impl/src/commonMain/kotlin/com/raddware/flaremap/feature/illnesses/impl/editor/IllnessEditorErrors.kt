package com.raddware.flaremap.feature.illnesses.impl.editor

import androidx.compose.runtime.Composable
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings

/**
 * The illness editor's error slot (UI-16): each of its own failures with its own message and the action that fits it,
 * "Try again" when loading again can help and Close when it cannot. It lands with the contract because the
 * architecture tests need every failure kind worded in the commit that declares it (S403, S582).
 */
internal fun illnessEditorErrorSlot(
    onIntent: (IllnessEditorIntent) -> Unit,
): @Composable (error: ScreenError, onRetry: () -> Unit) -> Unit = specificErrorSlot<IllnessEditorFailure> { failure ->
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
