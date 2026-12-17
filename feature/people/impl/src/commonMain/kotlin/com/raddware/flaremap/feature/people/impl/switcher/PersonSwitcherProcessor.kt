package com.raddware.flaremap.feature.people.impl.switcher

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.feature.people.api.PeopleNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val LOAD_KEY = "load"
private const val NAVIGATE_KEY = "navigate"
private const val CLOSE_KEY = "close"

/**
 * Observes the switcher's people through [source], makes a person active through [activePerson] and goes where the
 * user asks through [navigation] (NAV-03); it never writes State (MVI-07). A switch waits for the choice to be stored,
 * which runs to its end even if the switcher leaves (MVI-11), then closes the switcher; a tap on the active person
 * only closes it (S677). The undo offer a switch ends is ended by the app, which watches the active person (UI-11).
 */
internal class PersonSwitcherProcessor(
    private val source: SwitcherPeopleSource,
    private val activePerson: ActivePerson,
    private val navigation: PeopleNavigation,
) : Processor<PersonSwitcherIntent, PersonSwitcherState, PersonSwitcherPartial, Nothing> {
    override fun process(
        intent: PersonSwitcherIntent,
        state: () -> PersonSwitcherState,
    ): Flow<Output<PersonSwitcherPartial, Nothing>> = flow {
        when (intent) {
            PersonSwitcherIntent.Load, PersonSwitcherIntent.Retry -> {
                emit(Output.Partial(PersonSwitcherPartial.Loading))
                source.updates().collect { update -> emit(Output.Partial(update.toPartial())) }
            }

            is PersonSwitcherIntent.Switch ->
                if (state().people.any { it.id == intent.id && it.active }) {
                    navigation.closeSwitcher()
                } else {
                    when (activePerson.select(intent.id)) {
                        is Outcome.Success -> navigation.closeSwitcher()
                        is Outcome.Failure -> emit(Output.Partial(PersonSwitcherPartial.SwitchFailed(intent.id)))
                    }
                }

            PersonSwitcherIntent.AddPerson -> navigation.addPersonFromSwitcher()

            PersonSwitcherIntent.Close -> navigation.closeSwitcher()

            is PersonSwitcherIntent.DismissNotice -> emit(
                Output.Partial(PersonSwitcherPartial.NoticeCleared(intent.id)),
            )
        }
    }

    override fun failureOutput(
        intent: PersonSwitcherIntent,
        failure: Throwable,
    ): Output<PersonSwitcherPartial, Nothing>? = when (intent) {
        PersonSwitcherIntent.Load, PersonSwitcherIntent.Retry ->
            Output.Partial(PersonSwitcherPartial.Failed(ScreenError.Unexpected))

        is PersonSwitcherIntent.Switch -> Output.Partial(PersonSwitcherPartial.SwitchFailed(intent.id))

        PersonSwitcherIntent.AddPerson,
        PersonSwitcherIntent.Close,
        is PersonSwitcherIntent.DismissNotice,
        -> null
    }
}

private fun SwitcherUpdate.toPartial(): PersonSwitcherPartial = when (this) {
    is SwitcherUpdate.Rows -> PersonSwitcherPartial.Loaded(rows)
    SwitcherUpdate.TodayFailed -> PersonSwitcherPartial.TodayFailed
    is SwitcherUpdate.Failed -> PersonSwitcherPartial.Failed(error.toSwitcherFailure())
}

/** Every repository error means the people did not load; a new error kind must be placed here (UI-16). */
private fun AppError.toSwitcherFailure(): PersonSwitcherFailure = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        PersonSwitcherFailure.DidNotLoad
}

/**
 * How each switcher intent runs (MVI-12): a new load ends the running one's subscription and takes its place. A
 * switch and "Add person" share one key, so taps in the same event, or while a switch is being stored, act once.
 * Close has its own key, so it closes the switcher even while a switch is being stored, as Back, Escape and a press
 * outside do (ADR 0004, amendment of 2026-12-17, section 6); the switch's own close then pops nothing. Each dismissal
 * runs on its own, so two in one frame each remove their notice.
 */
internal fun personSwitcherPolicy(intent: PersonSwitcherIntent): IntentPolicy = when (intent) {
    PersonSwitcherIntent.Load, PersonSwitcherIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)
    is PersonSwitcherIntent.Switch, PersonSwitcherIntent.AddPerson -> IntentPolicy.Once(NAVIGATE_KEY)
    PersonSwitcherIntent.Close -> IntentPolicy.Once(CLOSE_KEY)
    is PersonSwitcherIntent.DismissNotice -> IntentPolicy.Concurrent
}
