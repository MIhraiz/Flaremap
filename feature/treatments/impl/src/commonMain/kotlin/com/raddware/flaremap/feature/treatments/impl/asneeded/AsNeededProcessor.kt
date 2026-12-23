package com.raddware.flaremap.feature.treatments.impl.asneeded

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.common.TimeZoneSource
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.treatments.TreatmentRepository
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.treatments.api.AsNeededRoute
import com.raddware.flaremap.feature.treatments.api.TreatmentsNavigation
import com.raddware.flaremap.feature.treatments.impl.switchLatest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

private const val LOAD_KEY = "load"
private const val FORM_KEY = "form"
private const val SAVE_KEY = "save"
private const val LEAVE_KEY = "leave"

private typealias Emit = FlowCollector<Output<AsNeededPartial, Nothing>>

/** What the log reads and writes with: the store, the time and zone of the use, and the save that outlives it. */
internal class UseLog(
    val treatments: TreatmentRepository,
    val clock: Clock,
    val zones: TimeZoneSource,
    val saves: UseSaves,
)

/**
 * Follows the treatment of [route] and logs one use of it; it never writes State (MVI-07). The save runs to the end
 * even if the screen leaves and then tells a failure itself ([UseSaves], MVI-11); while the form is here a failure
 * leaves it as typed (UI-12). After a use it leaves through [navigation] (NAV-03).
 */
internal class AsNeededProcessor(
    private val route: AsNeededRoute,
    private val activePerson: ActivePerson,
    private val log: UseLog,
    private val navigation: TreatmentsNavigation,
) : Processor<AsNeededIntent, AsNeededState, AsNeededPartial, Nothing> {
    override fun process(intent: AsNeededIntent, state: () -> AsNeededState): Flow<Output<AsNeededPartial, Nothing>> =
        flow {
            when (intent) {
                AsNeededIntent.Load -> load()

                is AsNeededIntent.ReasonChanged -> emit(AsNeededPartial.ReasonChanged(intent.reason))

                AsNeededIntent.Save -> save(state())

                is AsNeededIntent.Back -> when (state().backAction(intent.pendingInput)) {
                    AsNeededBack.Wait -> Unit
                    AsNeededBack.Ask -> emit(AsNeededPartial.DiscardAsked)
                    AsNeededBack.Leave -> leave()
                }

                AsNeededIntent.ConfirmDiscard -> if (!state().hasLeft) leave()

                AsNeededIntent.DismissConfirm -> emit(AsNeededPartial.DiscardDismissed)
            }
        }

    override fun failureOutput(intent: AsNeededIntent, failure: Throwable): Output<AsNeededPartial, Nothing>? =
        when (intent) {
            AsNeededIntent.Load -> Output.Partial(AsNeededPartial.Failed(ScreenError.Unexpected))

            AsNeededIntent.Save -> Output.Partial(AsNeededPartial.Rejected(AsNeededError.SaveFailed))

            is AsNeededIntent.ReasonChanged,
            is AsNeededIntent.Back,
            AsNeededIntent.ConfirmDiscard,
            AsNeededIntent.DismissConfirm,
            -> null
        }

    private suspend fun Emit.emit(partial: AsNeededPartial) = emit(Output.Partial(partial))

    /** The treatment of the active person; a person switch away from its owner makes it removed here. */
    private suspend fun Emit.load() {
        emit(AsNeededPartial.Loading)
        activePerson.observe().switchLatest { person ->
            when (person) {
                is Outcome.Failure -> flowOf(person.error.toLoadPartial())
                is Outcome.Success -> person.value?.let { follow(it.id) } ?: flowOf(AsNeededPartial.Removed)
            }
        }.collect { emit(it) }
    }

    private fun follow(personId: String): Flow<AsNeededPartial> = log.treatments.observe(personId).map { all ->
        when (all) {
            is Outcome.Failure -> all.error.toLoadPartial()

            is Outcome.Success -> {
                val name = all.value.firstOrNull { it.id == route.treatmentId }?.name
                if (name == null) AsNeededPartial.Removed else AsNeededPartial.Loaded(name)
            }
        }
    }

    private suspend fun Emit.save(current: AsNeededState) {
        if (current.phase !is ScreenPhase.Content || current.saving || current.hasLeft) return
        if (!current.isReasonValid) {
            emit(AsNeededPartial.Rejected(AsNeededError.ReasonTooLong))
            return
        }
        emit(AsNeededPartial.Saving)
        val use = NewUse(route.treatmentId, log.clock.now(), log.zones.zoneId(), current.reason)
        when (val result = log.saves.log(use)) {
            is Outcome.Success -> leave()
            is Outcome.Failure -> emit(result.error.toSavePartial())
        }
    }

    /** The log is done: it changes nothing from now on, then asks for the log numbered as it is to leave. */
    private suspend fun Emit.leave() {
        emit(AsNeededPartial.Left)
        navigation.closeAsNeeded(route.opening)
    }
}

/** Every repository error while loading; a new error kind must be placed here (UI-16). */
private fun AppError.toLoadPartial(): AsNeededPartial = when (this) {
    AppError.NotFound -> AsNeededPartial.Removed

    AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        AsNeededPartial.Failed(AsNeededFailure.DidNotLoad)
}

/** Every repository error of a save: its own message each (UI-16); a new error kind must be placed here. */
private fun AppError.toSavePartial(): AsNeededPartial = when (this) {
    AppError.NotFound -> AsNeededPartial.Removed

    AppError.Invalid -> AsNeededPartial.Rejected(AsNeededError.NotInUse)

    AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        AsNeededPartial.Rejected(AsNeededError.SaveFailed)
}

/**
 * How each intent of the log runs (MVI-12): a new load takes the running one's place; typing and the discard question
 * apply in order; one save and one leave run at a time.
 */
internal fun asNeededPolicy(intent: AsNeededIntent): IntentPolicy = when (intent) {
    AsNeededIntent.Load -> IntentPolicy.Latest(LOAD_KEY)
    is AsNeededIntent.ReasonChanged, AsNeededIntent.DismissConfirm -> IntentPolicy.Ordered(FORM_KEY)
    AsNeededIntent.Save -> IntentPolicy.Once(SAVE_KEY)
    is AsNeededIntent.Back, AsNeededIntent.ConfirmDiscard -> IntentPolicy.Once(LEAVE_KEY)
}
