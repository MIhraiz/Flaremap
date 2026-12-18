package com.raddware.flaremap.feature.illnesses.impl.templates

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppListRow
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings

/**
 * The templates screen's error slot (UI-16): its own failure with its own message and "Try again", and for a failure
 * with no kind the default slot's, each with "Blank" directly under it, because Blank needs no template. The block sits
 * where `ScreenStateLayout` centres every error, clear of the side and bottom system bars. It lands with the contract
 * because the architecture tests need every failure kind worded in the commit that declares it (S403, S582); the screen
 * takes it over with its own commit.
 */
internal fun templatesErrorSlot(
    onIntent: (TemplatesIntent) -> Unit,
): @Composable (error: ScreenError, onRetry: () -> Unit) -> Unit {
    val failureSlot = specificErrorSlot<TemplatesFailure> { failure ->
        val strings = currentIllnessesStrings()
        when (failure) {
            TemplatesFailure.DidNotLoad -> ErrorState(
                message = strings.templatesDidNotLoad,
                action = ErrorStateAction(
                    strings.tryAgain,
                    onClick = { onIntent(TemplatesIntent.Retry) },
                    icon = AppIcons.Retry,
                ),
            )
        }
    }
    return { error, onRetry ->
        val insets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        Column(Modifier.windowInsetsPadding(insets)) {
            failureSlot(error, onRetry)
            AppListRow(
                title = currentIllnessesStrings().blank,
                onClick = { onIntent(TemplatesIntent.Blank) },
                modifier = Modifier.padding(horizontal = AppTheme.spacing.screenMargin.of(AppTheme.windowSize)),
            )
        }
    }
}
