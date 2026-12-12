package com.raddware.flaremap.feature.illnesses.impl.list

import androidx.compose.runtime.Composable
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings

/**
 * The list's error slot (UI-16): each of its own failures with its message and action, [retry] for "Try again". A
 * failure with no kind goes to the default slot.
 */
internal fun illnessesErrorSlot(retry: () -> Unit): @Composable (ScreenError, () -> Unit) -> Unit =
    specificErrorSlot<IllnessesFailure> { failure ->
        val strings = currentIllnessesStrings()
        when (failure) {
            IllnessesFailure.DidNotLoad -> ErrorState(
                message = strings.didNotLoad,
                action = ErrorStateAction(strings.tryAgain, onClick = retry, icon = AppIcons.Retry),
            )
        }
    }
