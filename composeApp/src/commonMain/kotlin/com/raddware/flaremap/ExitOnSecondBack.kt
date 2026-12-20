package com.raddware.flaremap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.core.toast.PlainToastTimeout
import kotlinx.coroutines.delay
import kotlin.time.Duration

/**
 * How long a second Back leaves the app: the time the toast is shown (owner, 2026-12-05; S15). The toast library's
 * own plain-toast time, so the two cannot drift apart.
 */
internal val ExitConfirmationWindow: Duration = PlainToastTimeout

/**
 * Back at the start destination's root, or at onboarding shown alone (ADR 0014), does not leave the app at once (owner,
 * 2026-12-05): the first Back sends [ShellMessage.PressBackAgainToExit], and for [window] after it this takes no Back,
 * so a second one reaches the platform, which leaves the app. Only where [leavesAppAtRoot]; elsewhere it takes no Back
 * at all. The wait is not saved: a root restored during it (activity recreated, process ended) asks again.
 * Compose it before the host, so every Back handler of the host and of the screens comes first.
 */
@Composable
internal fun ExitOnSecondBack(
    navigator: Navigator,
    leavesAppAtRoot: Boolean,
    messages: ShellMessages,
    window: Duration = ExitConfirmationWindow,
) {
    var waitingForSecondBack by remember { mutableStateOf(false) }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = leavesAppAtRoot && !navigator.canGoBack && !waitingForSecondBack,
    ) {
        waitingForSecondBack = true
        messages.show(ShellMessage.PressBackAgainToExit)
    }
    if (waitingForSecondBack) {
        LaunchedEffect(Unit) {
            delay(window)
            waitingForSecondBack = false
        }
    }
}
