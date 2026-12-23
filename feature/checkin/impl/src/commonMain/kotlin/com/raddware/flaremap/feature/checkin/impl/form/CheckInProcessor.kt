package com.raddware.flaremap.feature.checkin.impl.form

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckInSave
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.feature.checkin.api.CheckInNavigation
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.transform

private const val LOAD_KEY = "load"
private const val SAVE_KEY = "save"
private const val QUESTION_KEY = "question"
private const val OPEN_KEY = "open"
private const val LEAVE_KEY = "leave"

private typealias Emit = FlowCollector<Output<CheckInPartial, Nothing>>

/**
 * Fills the check-in of [route], saves it and leaves through [navigation] (NAV-03, NAV-06); it never writes State
 * (MVI-07). It stays with the person it was opened for: a "Try again" and the save use that person, whoever is active
 * by then, so an entry never lands on somebody else (S1123). Only while they have no illness, so with nothing to enter,
 * it goes over to whoever becomes active, because "Add illness" adds to that person (S1134). The save runs to the end
 * in the repository even if the screen leaves (MVI-11). The route's sheet and day are read by rows 2 and 5 of the plan;
 * nothing opens one yet.
 */
internal class CheckInProcessor(
    private val route: CheckInRoute,
    private val source: CheckInSource,
    private val navigation: CheckInNavigation,
) : Processor<CheckInIntent, CheckInState, CheckInPartial, Nothing> {
    override fun process(intent: CheckInIntent, state: () -> CheckInState): Flow<Output<CheckInPartial, Nothing>> =
        flow {
            when (intent) {
                CheckInIntent.Load -> load(state())

                is CheckInIntent.ToggleIllness -> emit(CheckInPartial.IllnessToggled(intent.illnessId))

                is CheckInIntent.ChangeValue -> emit(CheckInPartial.ValueChanged(intent.metricId, intent.value))

                is CheckInIntent.ChangeNote ->
                    emit(CheckInPartial.NoteChanged(intent.metricId, intent.text, intent.revision))

                is CheckInIntent.InputPending -> emit(CheckInPartial.InputPending(intent.metricId, intent.isPending))

                is CheckInIntent.InputInvalid -> emit(CheckInPartial.InputInvalid(intent.metricId, intent.isInvalid))

                is CheckInIntent.RepeatLast -> emit(CheckInPartial.LastRepeated(intent.illnessId))

                CheckInIntent.Save -> save(state())

                CheckInIntent.AddIllness -> navigation.addIllness()

                is CheckInIntent.Back -> when (state().backAction(intent.pendingInput)) {
                    CheckInBack.Wait -> Unit
                    CheckInBack.Ask -> emit(CheckInPartial.Asked(CheckInQuestion.Discard))
                    CheckInBack.Leave -> leave()
                }

                CheckInIntent.ConfirmDiscard -> if (state().question == CheckInQuestion.Discard) leave()

                CheckInIntent.DismissQuestion -> emit(CheckInPartial.QuestionDismissed)

                CheckInIntent.DismissError -> emit(CheckInPartial.ErrorDismissed)
            }
        }

    override fun failureOutput(intent: CheckInIntent, failure: Throwable): Output<CheckInPartial, Nothing>? =
        when (intent) {
            CheckInIntent.Load -> Output.Partial(CheckInPartial.Failed(ScreenError.Unexpected))

            CheckInIntent.Save -> Output.Partial(CheckInPartial.Rejected(CheckInError.SaveFailed))

            is CheckInIntent.ToggleIllness,
            is CheckInIntent.ChangeValue,
            is CheckInIntent.ChangeNote,
            is CheckInIntent.InputPending,
            is CheckInIntent.InputInvalid,
            is CheckInIntent.RepeatLast,
            CheckInIntent.AddIllness,
            is CheckInIntent.Back,
            CheckInIntent.ConfirmDiscard,
            CheckInIntent.DismissQuestion,
            CheckInIntent.DismissError,
            -> null
        }

    private suspend fun Emit.emit(partial: CheckInPartial) = emit(Output.Partial(partial))

    private suspend fun Emit.load(current: CheckInState) {
        emit(CheckInPartial.Loading)
        val person = current.person ?: when (val active = source.activePerson().first()) {
            is Outcome.Failure -> return emit(CheckInPartial.Failed(CheckInFailure.DidNotLoad))

            // With nobody there is no illness either, as on the Illnesses list.
            is Outcome.Success -> active.value ?: return emit(CheckInPartial.Loaded(null, emptyList()))
        }
        emit(CheckInPartial.PersonFound(person))
        followOn(person)
    }

    /** Follows what the check-in offers [person], then the person it goes over to, and so on. */
    private tailrec suspend fun Emit.followOn(person: CheckInPerson) {
        val next = follow(person) ?: return
        emit(CheckInPartial.PersonChanged(next))
        followOn(next)
    }

    /**
     * Follows what the check-in offers [person]. Returns the person to go over to: the one made active while [person],
     * who is still there, has no illness. A deleted one is told instead (S1133).
     */
    private suspend fun Emit.follow(person: CheckInPerson): CheckInPerson? {
        val next = combine(source.illnesses(person.id), source.activePerson()) { illnesses, active ->
            Offer(illnesses, (active as? Outcome.Success)?.value)
        }.runningReduce { old, new ->
            new.copy(isNews = new.illnesses != old.illnesses)
        }.transform { offer ->
            if (offer.isNews) this@follow.emit(offer.illnesses.toPartial(person))
            if (offer.hasNoIllness && offer.active != null && offer.active.id != person.id) emit(offer.active)
        }.firstOrNull()
        val left = if (next == null) null else source.illnesses(person.id).first()
        if (left is Outcome.Failure) emit(left.toPartial(person))
        return next.takeIf { left is Outcome.Success }
    }

    /** Save is disabled while there is nothing to save; this guards the write all the same. */
    private suspend fun Emit.save(current: CheckInState) {
        val person = current.person
        if (person == null || !current.canSave) return
        emit(CheckInPartial.Saving)
        when (val result = source.save(person.id, current.entries)) {
            is Outcome.Failure -> emit(result.error.toSaveFailure())

            is Outcome.Success -> when (val save = result.value) {
                is CheckInSave.Saved -> leave()

                is CheckInSave.EntryTaken -> {
                    val taken = current.selected.firstOrNull { it.id == save.illnessId }
                    val error = taken?.let { CheckInError.EntryTaken(it.name) } ?: CheckInError.SaveFailed
                    emit(CheckInPartial.Rejected(error))
                }
            }
        }
    }

    /** Leaves with nothing more to lose or to enter: under another screen it goes only once that one closes. */
    private suspend fun Emit.leave() {
        emit(CheckInPartial.Left)
        navigation.closeCheckIn(route.opening)
    }
}

/** The [illnesses] with who is [active] then; [isNews] when it is not only the active person that changed. */
private data class Offer(
    val illnesses: Outcome<List<CheckInIllness>>,
    val active: CheckInPerson?,
    val isNews: Boolean = true,
) {
    val hasNoIllness: Boolean get() = illnesses is Outcome.Success && illnesses.value.isEmpty()
}

private fun Outcome<List<CheckInIllness>>.toPartial(person: CheckInPerson): CheckInPartial = when (this) {
    is Outcome.Failure -> error.toLoadFailure()
    is Outcome.Success -> CheckInPartial.Loaded(person, value)
}

/** Every error of following the illnesses; a new error kind must be placed here (UI-16). */
private fun AppError.toLoadFailure(): CheckInPartial = when (this) {
    AppError.NotFound -> CheckInPartial.PersonGone

    AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        CheckInPartial.Failed(CheckInFailure.DidNotLoad)
}

/** Every error of a save; a new error kind must be placed here (UI-16). */
private fun AppError.toSaveFailure(): CheckInPartial = when (this) {
    AppError.NotFound -> CheckInPartial.PersonGone

    AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        CheckInPartial.Rejected(CheckInError.SaveFailed)
}

/**
 * How each check-in intent runs (MVI-12): a new load takes the place of the running one; one save runs at a time; the
 * question and the banner are answered in order; opening another screen and leaving run once at a time.
 *
 * Changes to the form run side by side and still apply in the order they were made: each is one partial, emitted
 * without waiting for anything. `Ordered` would hand them on some turns of the main queue later, and a navigation in
 * the same moment could be judged without them (ADR 0004, amendment of 2026-12-20).
 */
internal fun checkInPolicy(intent: CheckInIntent): IntentPolicy = when (intent) {
    CheckInIntent.Load -> IntentPolicy.Latest(LOAD_KEY)

    is CheckInIntent.ToggleIllness,
    is CheckInIntent.ChangeValue,
    is CheckInIntent.ChangeNote,
    is CheckInIntent.InputPending,
    is CheckInIntent.InputInvalid,
    is CheckInIntent.RepeatLast,
    -> IntentPolicy.Concurrent

    CheckInIntent.Save -> IntentPolicy.Once(SAVE_KEY)

    CheckInIntent.DismissQuestion, CheckInIntent.DismissError -> IntentPolicy.Ordered(QUESTION_KEY)

    CheckInIntent.AddIllness -> IntentPolicy.Once(OPEN_KEY)

    is CheckInIntent.Back, CheckInIntent.ConfirmDiscard -> IntentPolicy.Once(LEAVE_KEY)
}
