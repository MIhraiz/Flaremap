package com.raddware.flaremap

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.onboarding.OnboardingProgress
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.StorageCause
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
internal sealed interface StartState {
    /** No attempt to open the data has ended, or the app cannot be shown yet: see [Decided]. */
    data object Reading : StartState

    /** The data could not be opened, for [cause], and no start was decided yet (S910; ADR 0015). */
    data class Failed(val cause: StorageCause) : StartState

    /** The settings are read and the navigator is on the start's root. It stays so for the process. */
    data object Decided : StartState
}

/** The cause itself, which a State shows only once it is reduced; `null` while there is none and once decided. */
internal val StartFollower.causeNow: StorageCause? get() = (state.value as? StartState.Failed)?.cause

/** What [StartFollower] logs; no user data (SEC-01). */
internal enum class StartEvent : LogEvent {
    /**
     * Whether anyone exists, and the onboarding step, could not be read; it is read again after a pause. Logged once
     * for each run of failed reads.
     */
    StartUnreadable,

    /** The data could not be opened, by cause. Logged once until the cause changes, not at every attempt. */
    DataDamaged,
    DataNewerVersion,
    DataNoSpace,
    DataInUse,
    DataLibraryNotLoaded,
    DataResetPending,
    DataNotKnown,
}

private fun eventOf(cause: StorageCause): StartEvent = when (cause) {
    StorageCause.Damaged -> StartEvent.DataDamaged
    StorageCause.NewerVersion -> StartEvent.DataNewerVersion
    StorageCause.NoSpace -> StartEvent.DataNoSpace
    StorageCause.InUse -> StartEvent.DataInUse
    StorageCause.LibraryNotLoaded -> StartEvent.DataLibraryNotLoaded
    StorageCause.ResetPending -> StartEvent.DataResetPending
    StorageCause.NotKnown -> StartEvent.DataNotKnown
}

/**
 * Puts the navigator on the root the stored data asks for, onboarding or the app, and follows it (ADR 0014, decision 4
 * and the amendment of 2026-12-20). One for the process, while [follow] starts again with the root.
 *
 * The first start comes with the open data (ADR 0015). [StartupSettings] makes the first attempt to open it; while the
 * data cannot be opened this shows the start error and tries again. Once the start is decided it acts on one thing
 * only, that nobody exists: an unfinished step with a person is reached only inside onboarding, and onboarding is left
 * by its own finish, so that what opens next is queued with the leave. A failed read is never taken for "nobody": the
 * app stays as it is.
 */
@Single
internal class StartFollower(
    private val opening: DataOpening,
    private val startup: StartupSettings,
    private val progress: OnboardingProgress,
    private val navigator: AppNavigator,
    private val logger: AppLogger,
) {
    private val current = MutableStateFlow<StartState>(StartState.Reading)

    // Conflated: a tap while an attempt runs ends the pause after it, and however many come, one more attempt waits.
    private val retries = Channel<Unit>(Channel.CONFLATED)

    // Counts the attempts that ended here, so one who asked for one can wait for it.
    private val ended = MutableStateFlow(0)

    // Whether the last read failed, so a run of failures is logged once and not every pause.
    private var isFailing = false

    val state: StateFlow<StartState> = current.asStateFlow()

    /**
     * How often the data could not be opened for another cause than before. Raised before [state] has the new cause, so
     * whoever compares two of these misses no change, not even one that was undone before the State showed it (S1189).
     *
     * Main thread only: a plain `var`, written where [follow] runs and read by [StartFreshConfirmation]. If [follow]
     * ever moves off the main thread, this must become atomic.
     */
    var causeChanges: Int = 0
        private set

    /**
     * Applies the start and each change, trying again after a failure, until the caller is cancelled. Main thread only
     * (see [causeChanges]).
     */
    suspend fun follow(): Nothing {
        if (current.value != StartState.Decided) decide(firstStart())
        followSetting(read = progress::observeStart, pause = ::pause) { outcome ->
            when (outcome) {
                is Outcome.Failure -> {
                    if (!isFailing) logger.warn(LogTag.App, StartEvent.StartUnreadable)
                    isFailing = true
                }

                is Outcome.Success -> {
                    isFailing = false
                    keep(outcome.value)
                }
            }
        }
    }

    /**
     * "Try again" on the start error: tries now instead of after the pause, and answers how the data was after the next
     * attempt that ended. That attempt may have been running already;
     * [state] says the same by then. Data that is open is not tried again. It waits while a copy or a delete runs.
     */
    suspend fun tryAgainNow(): DataState {
        if (opening.state.value !is DataState.Opened) {
            val before = ended.value
            retries.trySend(Unit)
            ended.first { it != before }
        }
        return opening.state.value
    }

    private suspend fun pause() {
        withTimeoutOrNull(SETTING_READ_PAUSE) { retries.receive() }
    }

    /** The start that was read when the data opened. The first attempt is not made here, only waited for. */
    private suspend fun firstStart(): StartPoint {
        var state = opening.state.first { it != DataState.NotTried }
        if (state is DataState.Refused) fail(state.cause)
        while (state !is DataState.Opened) {
            pause()
            state = opening.open()
            if (state is DataState.Refused) fail(state.cause)
            ended.value++
        }
        return state.start
    }

    private fun fail(cause: StorageCause) {
        val failed = StartState.Failed(cause)
        if (current.value != failed) {
            logger.warn(LogTag.App, eventOf(cause))
            // On the main thread, as [follow] is.
            causeChanges++
        }
        current.value = failed
    }

    /**
     * The navigator's changes are queued (NAV-04), so the start is decided only once the shown root agrees with it, and
     * once the settings are read, so the app's first frame is in them. Data that opened late has the start error shown
     * until then (S1084).
     */
    private suspend fun decide(start: StartPoint) {
        val isOnboarding = start is StartPoint.Onboarding
        if (isOnboarding) navigator.enterOnboarding() else navigator.leaveOnboarding()
        navigator.activeDestination.first { (it == OnboardingRoute) == isOnboarding }
        startup.isReady.first { it }
        current.value = StartState.Decided
    }

    private fun keep(start: StartPoint) {
        if (start is StartPoint.Onboarding && start.nobody) navigator.enterOnboarding()
    }
}
