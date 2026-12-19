package com.raddware.flaremap.feature.today.impl.today

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppAvatarButton
import com.raddware.flaremap.core.designsystem.AppIconButton
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppMenuAnchor
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.designsystem.appMenuAnchor
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.identityOf
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.today.impl.currentTodayStrings

/**
 * Today: its top bar, then the phase through `ScreenStateLayout` (UI-06). The bar stands outside the phase, so Settings
 * is there whatever happens to the person. Content is blank until the cards are built (P1 plan, `today` row 0). The
 * person's own failure is worded here (UI-16); a failure with no kind stays the default slot's. [TodayState.notice] is
 * sent as a toast by the entry, not drawn here. The whole screen, the bar included, stands beside the shell's rail on a
 * wider window (S120).
 */
@Composable
internal fun TodayScreen(state: TodayState, onIntent: (TodayIntent) -> Unit, modifier: Modifier = Modifier) {
    val retry = { onIntent(TodayIntent.Retry) }
    val strings = currentTodayStrings()
    Column(modifier = modifier.fillMaxSize().padding(start = AppTheme.shellStartInset)) {
        TodayTopBar(state.person, onIntent)
        ScreenStateLayout(
            phase = state.phase,
            onRetry = retry,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            slots = ScreenStateSlots(
                error = specificErrorSlot<TodayFailure> { failure ->
                    when (failure) {
                        TodayFailure.DidNotLoad -> ErrorState(
                            message = strings.didNotLoad,
                            action = ErrorStateAction(strings.tryAgain, onClick = retry, icon = AppIcons.Retry),
                        )
                    }
                },
            ),
        ) {}
    }
}

/**
 * [person]'s avatar, which opens the person switcher and is what that menu opens under (S732), the title, and Settings.
 * With no person there is no avatar, and the title stands at the screen margin (S930).
 */
@Composable
private fun TodayTopBar(person: TodayPerson?, onIntent: (TodayIntent) -> Unit, modifier: Modifier = Modifier) {
    val strings = currentTodayStrings()
    AppTopBar(
        title = strings.title,
        modifier = modifier,
        start = person?.let {
            {
                AppAvatarButton(
                    identity = identityOf(it.name, it.accent, it.shape),
                    contentDescription = strings.switchPerson(it.name),
                    onClick = { onIntent(TodayIntent.OpenPersonSwitcher) },
                    modifier = Modifier.appMenuAnchor(AppMenuAnchor.PersonAvatar),
                )
            }
        },
    ) {
        AppIconButton(
            AppIcons.Settings,
            contentDescription = strings.settings,
            onClick = { onIntent(TodayIntent.OpenSettings) },
        )
    }
}

@Preview
@Composable
private fun TodayScreenPreview(
    @PreviewParameter(TodayPreviewProvider::class) preview: ThemedPreviewParameter<TodayState>,
) {
    AppPreview(preview.config) {
        TodayScreen(state = preview.value, onIntent = {})
    }
}
