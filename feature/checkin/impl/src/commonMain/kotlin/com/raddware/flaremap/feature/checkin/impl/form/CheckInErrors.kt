package com.raddware.flaremap.feature.checkin.impl.form

import androidx.compose.runtime.Composable
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.checkin.impl.currentCheckInStrings

/** The check-in's error slot: its own failures in its own words, each with the action that fits it (UI-16). */
internal fun checkInErrorSlot(
    onIntent: (CheckInIntent) -> Unit,
): @Composable (error: ScreenError, onRetry: () -> Unit) -> Unit = specificErrorSlot<CheckInFailure> { failure ->
    val strings = currentCheckInStrings()
    when (failure) {
        CheckInFailure.DidNotLoad -> ErrorState(
            message = strings.didNotLoad,
            action = ErrorStateAction(
                strings.tryAgain,
                onClick = { onIntent(CheckInIntent.Load) },
                icon = AppIcons.Retry,
            ),
        )

        CheckInFailure.PersonGone -> ErrorState(
            message = strings.personRemoved,
            action = ErrorStateAction(strings.close, onClick = { onIntent(CheckInIntent.Back()) }),
        )
    }
}
