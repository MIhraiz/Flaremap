package com.raddware.flaremap.feature.settings.impl.trackers

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.trackers.TrackerDefinitionRepository
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.data.trackers.TrackerRepository
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val LOAD_KEY = "load"
private const val NAVIGATE_KEY = "navigate"

/**
 * Observes the offered trackers and the active person's switches, saves the switch the user flips and goes where the
 * user asks through [navigation] (NAV-03); it never writes State (MVI-07). A save that fails is a partial that names
 * the change (S520), never a throw. `Load` and `Retry` collect the streams until a newer one replaces them, so a
 * switch changed elsewhere, or another active person, shows without a reload.
 */
internal class TrackersProcessor(
    private val activePerson: ActivePerson,
    private val trackers: TrackerRepository,
    private val definitions: TrackerDefinitionRepository,
    private val navigation: SettingsNavigation,
    private val toasts: SettingsToasts<TrackersIntent>,
) : Processor<TrackersIntent, TrackersState, TrackersPartial, Nothing> {
    /** Held while a save and its result are handed on, so saves are applied in the order they were made (MVI-12). */
    private val saves = Mutex()

    override fun process(intent: TrackersIntent, state: () -> TrackersState): Flow<Output<TrackersPartial, Nothing>> =
        flow {
            when (intent) {
                TrackersIntent.Load, TrackersIntent.Retry -> {
                    // `Retry` is the notice's action too, so it clears the notice first; the start `Load` has none.
                    if (intent == TrackersIntent.Retry) emit(Output.Partial(TrackersPartial.RefreshNoticesCleared))
                    emit(Output.Partial(TrackersPartial.Loading))
                    values().collect { emit(Output.Partial(it)) }
                }

                is TrackersIntent.Switch -> save(intent.change)

                is TrackersIntent.DismissNotice -> emit(Output.Partial(TrackersPartial.NoticeCleared(intent.id)))

                TrackersIntent.Back -> navigation.leaveTrackers()
            }
        }

    override fun failureOutput(intent: TrackersIntent, failure: Throwable): Output<TrackersPartial, Nothing>? =
        when (intent) {
            TrackersIntent.Load, TrackersIntent.Retry ->
                Output.Partial(TrackersPartial.Failed(ScreenError.Unexpected))

            // A save that threw did not happen and is reported: its switch keeps nothing and the notice names it.
            is TrackersIntent.Switch -> Output.Partial(TrackersPartial.SaveThrew(intent.change))

            is TrackersIntent.DismissNotice,
            TrackersIntent.Back,
            -> null
        }

    /**
     * Saves [change]. A failed save keeps the position, sends its Error toast and waits for the toast's end on the
     * Store's scope (ADR 0011, decision 8): "Try again" (`Acted`) changes nothing, since its save reports its own
     * result; every other end shows the stored position again (S520).
     */
    private suspend fun FlowCollector<Output<TrackersPartial, Nothing>>.save(change: TrackerChange) {
        val failed = saves.withLock {
            when (trackers.setEnabled(change.personId, change.key.storedName, change.on)) {
                is Outcome.Success -> {
                    emit(Output.Partial(TrackersPartial.Saved(change)))
                    null
                }

                is Outcome.Failure -> {
                    val toast = toasts.show(didNotSaveToast(change, toasts))
                    emit(Output.Partial(TrackersPartial.SaveFailed(change, toast)))
                    toast
                }
            }
        }
        if (failed != null && failed.awaitEnded() != ToastEnd.Acted) {
            emit(Output.Partial(TrackersPartial.KeptReleased(change, failed)))
        }
    }

    /**
     * The offered trackers with the active person's switches, again for each change of either. A failed read, or
     * nobody to show, is the failure partial and ends that person's stream; the next person starts a new one.
     */
    private fun values(): Flow<TrackersPartial> = channelFlow {
        val offered = when (val read = definitions.definitions()) {
            is Outcome.Success -> read.value.map { it.key }

            is Outcome.Failure -> {
                send(TrackersPartial.Failed(read.error.toFailure()))
                return@channelFlow
            }
        }
        activePerson.observe().collectLatest { outcome ->
            when (outcome) {
                is Outcome.Failure -> send(TrackersPartial.Failed(outcome.error.toFailure()))

                is Outcome.Success -> {
                    val person = outcome.value
                    if (person == null) {
                        send(TrackersPartial.Failed(TrackersFailure.DidNotLoad))
                    } else {
                        switches(TrackersPerson(person.id, person.name), offered).collect { send(it) }
                    }
                }
            }
        }
    }

    private fun switches(person: TrackersPerson, offered: List<TrackerKey>): Flow<TrackersPartial> =
        trackers.observeEnabled(person.id).transformWhile { outcome ->
            when (outcome) {
                is Outcome.Success -> {
                    val on = outcome.value.mapNotNull { stored -> offered.firstOrNull { it.storedName == stored } }
                    emit(TrackersPartial.Loaded(TrackersValues(person, offered, on.toSet())))
                }

                is Outcome.Failure -> emit(TrackersPartial.Failed(outcome.error.toFailure()))
            }
            outcome is Outcome.Success
        }
}

/** Every store error means the trackers did not load; a new error kind must be placed here (UI-16). */
private fun AppError.toFailure(): TrackersFailure = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        TrackersFailure.DidNotLoad
}

/**
 * How each Trackers intent runs (MVI-12): a new load ends the running one's subscription and takes its place; saves
 * run side by side, and `saves` keeps their results in the order they were made; taps in the same event navigate once.
 */
internal fun trackersPolicy(intent: TrackersIntent): IntentPolicy = when (intent) {
    TrackersIntent.Load, TrackersIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)

    // Concurrent, because a failed save waits for its toast and must not hold back later saves.
    is TrackersIntent.Switch -> IntentPolicy.Concurrent

    // Concurrent: two dismissals in one frame are two removals, and none may be dropped.
    is TrackersIntent.DismissNotice -> IntentPolicy.Concurrent

    TrackersIntent.Back -> IntentPolicy.Once(NAVIGATE_KEY)
}
