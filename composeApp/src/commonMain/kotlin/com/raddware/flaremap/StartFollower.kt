package com.raddware.flaremap

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.onboarding.OnboardingProgress
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.annotation.Single

/** What the root shows for the start (ADR 0014): the logo, the start error, or the app's host. */
internal enum class StartState {
    /** The start has not been read, or the navigator is not on its root yet. */
    Reading,

    /** The start could not be read and none was decided yet (S910). */
    Failed,

    /** The navigator is on the start's root. It stays so for the process. */
    Decided,
}

/** What [StartFollower] logs; no user data (SEC-01). */
internal enum class StartEvent : LogEvent {
    /**
     * Whether anyone exists, and the onboarding step, could not be read; it is read again after a pause. Logged once
     * for each run of failed reads, so a store that never opens does not fill the log.
     */
    StartUnreadable,
}

/**
 * Puts the navigator on the root the stored data asks for, onboarding or the app, and follows it (ADR 0014, decision 4
 * and the amendment of 2026-12-20). One for the process, while [follow] starts again with the root.
 *
 * Until the first start is decided it goes both ways. After that it acts on one thing only, that nobody exists: an
 * unfinished step with a person is reached only inside onboarding, and onboarding is left by its own finish, so that
 * what opens next is queued with the leave. A failed read is never taken for "nobody": before a start is decided it is
 * the start error, and later the app stays as it is.
 */
@Single
internal class StartFollower(
    private val progress: OnboardingProgress,
    private val navigator: AppNavigator,
    private val logger: AppLogger,
) {
    private val current = MutableStateFlow(StartState.Reading)

    // Conflated: a tap while a read runs ends the pause after it, and however many taps come, one more read waits.
    private val retries = Channel<Unit>(Channel.CONFLATED)

    // Whether the last read failed, so a run of failures is logged once and not every pause.
    private var isFailing = false

    val state: StateFlow<StartState> = current.asStateFlow()

    /** Applies the start and each change, reading it again after a failed read, until the caller is cancelled. */
    suspend fun follow(): Nothing = followSetting(
        read = progress::observeStart,
        pause = { withTimeoutOrNull(SETTING_READ_PAUSE) { retries.receive() } },
    ) { outcome ->
        when (outcome) {
            is Outcome.Failure -> {
                if (!isFailing) logger.warn(LogTag.App, StartEvent.StartUnreadable)
                isFailing = true
                if (current.value != StartState.Decided) current.value = StartState.Failed
            }

            is Outcome.Success -> {
                isFailing = false
                if (current.value == StartState.Decided) keep(outcome.value) else decide(outcome.value)
            }
        }
    }

    /** "Try again" on the start error: reads the start now instead of after the pause. */
    fun tryAgain() {
        retries.trySend(Unit)
    }

    /** The navigator's changes are queued (NAV-04), so the start is decided only once the shown root agrees with it. */
    private suspend fun decide(start: StartPoint) {
        val isOnboarding = start is StartPoint.Onboarding
        if (isOnboarding) navigator.enterOnboarding() else navigator.leaveOnboarding()
        navigator.activeDestination.first { (it == OnboardingRoute) == isOnboarding }
        current.value = StartState.Decided
    }

    private fun keep(start: StartPoint) {
        if (start is StartPoint.Onboarding && start.nobody) navigator.enterOnboarding()
    }
}
