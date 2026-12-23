package com.raddware.flaremap.feature.treatments.impl.list

import androidx.compose.runtime.Composable
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.treatments.impl.TreatmentsStrings

/** The list's error slot: its own failure, worded here (UI-16); the screen gives it to `ScreenStateLayout`. */
internal fun treatmentsErrorSlot(
    strings: TreatmentsStrings,
    onRetry: () -> Unit,
): @Composable (error: ScreenError, onRetry: () -> Unit) -> Unit = specificErrorSlot<TreatmentsFailure> { failure ->
    when (failure) {
        TreatmentsFailure.DidNotLoad -> ErrorState(
            message = strings.didNotLoad,
            action = ErrorStateAction(strings.tryAgain, onClick = onRetry, icon = AppIcons.Retry),
        )
    }
}
