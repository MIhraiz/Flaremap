package com.raddware.flaremap.feature.treatments.impl.asneeded

import androidx.compose.runtime.Composable
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.treatments.impl.TreatmentsStrings

/** The log's error slot: its own failures, each with its message and action (UI-16). */
internal fun asNeededErrorSlot(
    strings: TreatmentsStrings,
    onRetry: () -> Unit,
    onBack: () -> Unit,
): @Composable (error: ScreenError, onRetry: () -> Unit) -> Unit = specificErrorSlot<AsNeededFailure> { failure ->
    when (failure) {
        AsNeededFailure.DidNotLoad -> ErrorState(
            message = strings.log.treatmentDidNotLoad,
            action = ErrorStateAction(strings.tryAgain, onClick = onRetry, icon = AppIcons.Retry),
        )

        AsNeededFailure.Removed -> ErrorState(
            message = strings.log.removed,
            action = ErrorStateAction(strings.log.back, onClick = onBack),
        )
    }
}
