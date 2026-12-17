package com.raddware.flaremap.feature.people.impl.switcher

import androidx.compose.runtime.Composable
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.people.impl.currentPeopleStrings

/**
 * The switcher's error slot (UI-16): each of its own failures with its own message and the action that fits it; a
 * failure with no kind goes to the default slot. It lands with the contract because the architecture tests need every
 * failure kind worded in the commit that declares it (S403, S582).
 */
internal fun personSwitcherErrorSlot(
    onIntent: (PersonSwitcherIntent) -> Unit,
): @Composable (error: ScreenError, onRetry: () -> Unit) -> Unit = specificErrorSlot<PersonSwitcherFailure> { failure ->
    val strings = currentPeopleStrings()
    when (failure) {
        PersonSwitcherFailure.DidNotLoad -> ErrorState(
            message = strings.didNotLoad,
            action = ErrorStateAction(
                strings.tryAgain,
                onClick = { onIntent(PersonSwitcherIntent.Retry) },
                icon = AppIcons.Retry,
            ),
        )
    }
}
