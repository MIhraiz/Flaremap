package com.raddware.flaremap.feature.people.impl.list

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.feature.people.api.PeopleNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val LOAD_KEY = "load"
private const val NAVIGATE_KEY = "navigate"
private const val DISMISS_KEY = "dismiss"

/**
 * Observes the people the user may see and goes where the user asks through [navigation] (NAV-03); it never writes
 * State (MVI-07). `Load` and `Retry` collect the repository's stream until a newer one replaces them, so a person
 * added, changed or deleted elsewhere shows without a reload.
 */
internal class PeopleListProcessor(private val people: PersonRepository, private val navigation: PeopleNavigation) :
    Processor<PeopleListIntent, PeopleListState, PeopleListPartial, Nothing> {
    override fun process(
        intent: PeopleListIntent,
        state: () -> PeopleListState,
    ): Flow<Output<PeopleListPartial, Nothing>> = flow {
        when (intent) {
            PeopleListIntent.Load, PeopleListIntent.Retry -> {
                // `Retry` is the notice's action too, so it clears the notice first; the start `Load` has none.
                if (intent == PeopleListIntent.Retry) emit(Output.Partial(PeopleListPartial.NoticeCleared))
                emit(Output.Partial(PeopleListPartial.Loading))
                people.observeVisible().collect { result ->
                    val partial = when (result) {
                        is Outcome.Success -> PeopleListPartial.Loaded(result.value.map(Person::toRow))
                        is Outcome.Failure -> PeopleListPartial.Failed(result.error.toListFailure())
                    }
                    emit(Output.Partial(partial))
                }
            }

            // A person deleted meanwhile is the editor's to report: it shows them removed (MVI-02; S404).
            is PeopleListIntent.OpenPerson -> navigation.openPerson(intent.id)

            PeopleListIntent.AddPerson -> navigation.addPerson()

            PeopleListIntent.Back -> navigation.back()

            PeopleListIntent.DismissNotice -> emit(Output.Partial(PeopleListPartial.NoticeCleared))
        }
    }

    override fun failureOutput(intent: PeopleListIntent, failure: Throwable): Output<PeopleListPartial, Nothing>? =
        when (intent) {
            PeopleListIntent.Load, PeopleListIntent.Retry ->
                Output.Partial(PeopleListPartial.Failed(ScreenError.Unexpected))

            is PeopleListIntent.OpenPerson,
            PeopleListIntent.AddPerson,
            PeopleListIntent.Back,
            PeopleListIntent.DismissNotice,
            -> null
        }
}

/** The person as the list shows them. */
private fun Person.toRow(): PersonRow =
    PersonRow(id = id, name = name, accent = accent, shape = shape, relation = relation)

/**
 * Which failure the list shows for each repository error; a new error kind must be placed here (UI-16). Until the
 * screen step brings the list's own failure kind with its error slot, every error is the unknown failure (S403).
 */
private fun AppError.toListFailure(): ScreenError = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        ScreenError.Unexpected
}

/**
 * How each list intent runs (MVI-12): a new load ends the running one's subscription and takes its place. Opening a
 * person, "Add person" and Back share one key, so taps in the same event navigate once (S405).
 */
internal fun peopleListPolicy(intent: PeopleListIntent): IntentPolicy = when (intent) {
    PeopleListIntent.Load, PeopleListIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)
    is PeopleListIntent.OpenPerson, PeopleListIntent.AddPerson, PeopleListIntent.Back -> IntentPolicy.Once(NAVIGATE_KEY)
    PeopleListIntent.DismissNotice -> IntentPolicy.Once(DISMISS_KEY)
}
