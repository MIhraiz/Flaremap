package com.raddware.flaremap.feature.settings.impl.trackers

import androidx.compose.runtime.Composable
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.settings.impl.SettingsStrings

/**
 * Trackers' error slot (UI-16): its own failure is worded, "Couldn't load trackers" with "Try again" as [retry]; a
 * failure with no kind stays the default slot's. The screen takes it over when it lands.
 */
internal fun trackersErrorSlot(
    strings: SettingsStrings,
    retry: () -> Unit,
): @Composable (ScreenError, () -> Unit) -> Unit = specificErrorSlot<TrackersFailure> { failure ->
    when (failure) {
        TrackersFailure.DidNotLoad -> ErrorState(
            message = strings.trackersDidNotLoad,
            action = ErrorStateAction(strings.tryAgain, onClick = retry, icon = AppIcons.Retry),
        )
    }
}
