package com.raddware.flaremap.feature.people.impl.editor

import androidx.compose.runtime.Composable
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.people.impl.currentPeopleStrings

/**
 * The editor's error slot (UI-16): each of its own failures with its own message and the action that fits it; a failure
 * with no kind goes to the default slot. It lands with the contract because the architecture tests need every failure
 * kind worded in the commit that declares it; the screen takes it over with the screen (S403, S582).
 */
internal fun personEditorErrorSlot(
    onIntent: (PersonEditorIntent) -> Unit,
): @Composable (error: ScreenError, onRetry: () -> Unit) -> Unit = specificErrorSlot<PersonEditorFailure> { failure ->
    val strings = currentPeopleStrings()
    when (failure) {
        PersonEditorFailure.DidNotLoad -> ErrorState(
            message = strings.personDidNotLoad,
            action = ErrorStateAction(strings.tryAgain, { onIntent(PersonEditorIntent.Load) }, icon = AppIcons.Retry),
        )

        PersonEditorFailure.Removed -> ErrorState(
            message = strings.personRemoved,
            action = ErrorStateAction(strings.back, onClick = { onIntent(PersonEditorIntent.Back) }),
        )
    }
}
