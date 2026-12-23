package com.raddware.flaremap.feature.people.impl.editor

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.people.api.PeopleNavigation
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

private const val LOAD_KEY = "load"
private const val FORM_KEY = "form"
private const val WRITE_KEY = "write"
private const val CONFIRM_KEY = "confirm"
private const val LEAVE_KEY = "leave"

private typealias Emit = FlowCollector<Output<PersonEditorPartial, Nothing>>

/**
 * Observes the person and the people, writes the form and goes where the user asks through [navigation] (NAV-03); it
 * never writes State (MVI-07). [personId] is the route's: null adds a person. Each write runs to the end in the
 * repository even if the screen leaves (MVI-11), and a failure becomes an error in `Content` with the form untouched
 * (MVI-02, UI-12). A delete only runs after its confirmation (UI-11), and Close asks before dropping typed changes.
 */
internal class PersonEditorProcessor(
    route: PersonEditorRoute,
    private val people: PersonRepository,
    private val navigation: PeopleNavigation,
) : Processor<PersonEditorIntent, PersonEditorState, PersonEditorPartial, Nothing> {
    private val personId: String? = route.personId
    private val opening: Int = route.opening

    override fun process(
        intent: PersonEditorIntent,
        state: () -> PersonEditorState,
    ): Flow<Output<PersonEditorPartial, Nothing>> = flow {
        when (intent) {
            PersonEditorIntent.Load -> load()
            is PersonEditorIntent.NameChanged -> emit(PersonEditorPartial.NameChanged(intent.name))
            is PersonEditorIntent.InputPending -> emit(PersonEditorPartial.InputPending(intent.isPending))
            is PersonEditorIntent.AccentChosen -> emit(PersonEditorPartial.AccentChosen(intent.accent))
            is PersonEditorIntent.ShapeChosen -> emit(PersonEditorPartial.ShapeChosen(intent.shape))
            is PersonEditorIntent.RelationChosen -> emit(PersonEditorPartial.RelationChosen(intent.relation))
            PersonEditorIntent.DismissError -> emit(PersonEditorPartial.ErrorDismissed)
            PersonEditorIntent.Save -> save(state())
            PersonEditorIntent.ConfirmReplaceMe -> saveAsMe(state())
            PersonEditorIntent.AskDelete -> askDelete(state())
            PersonEditorIntent.ConfirmDelete -> delete(state())
            is PersonEditorIntent.Back -> back(intent, state())
            PersonEditorIntent.ConfirmDiscard -> if (!state().hasLeft) leave(navigation, opening)
            PersonEditorIntent.DismissConfirm -> emit(PersonEditorPartial.ConfirmDismissed)
        }
    }

    override fun failureOutput(intent: PersonEditorIntent, failure: Throwable): Output<PersonEditorPartial, Nothing>? =
        when (intent) {
            PersonEditorIntent.Load -> Output.Partial(PersonEditorPartial.Failed(ScreenError.Unexpected))

            PersonEditorIntent.Save, PersonEditorIntent.ConfirmReplaceMe -> Output.Partial(
                PersonEditorPartial.Rejected(PersonEditorError.SaveFailed),
            )

            PersonEditorIntent.ConfirmDelete -> Output.Partial(
                PersonEditorPartial.Rejected(PersonEditorError.DeleteFailed),
            )

            is PersonEditorIntent.NameChanged,
            is PersonEditorIntent.InputPending,
            is PersonEditorIntent.AccentChosen,
            is PersonEditorIntent.ShapeChosen,
            is PersonEditorIntent.RelationChosen,
            PersonEditorIntent.DismissError,
            PersonEditorIntent.AskDelete,
            is PersonEditorIntent.Back,
            PersonEditorIntent.ConfirmDiscard,
            PersonEditorIntent.DismissConfirm,
            -> null
        }

    private suspend fun Emit.emit(partial: PersonEditorPartial) = emit(Output.Partial(partial))

    /** Follows the person and the people: the first emission fills the form, later ones keep the count current. */
    private suspend fun Emit.load() {
        emit(PersonEditorPartial.Loading)
        val person = if (personId == null) flowOf(Outcome.Success(null)) else people.observe(personId)
        combine(person, people.observeVisible()) { one, all -> one to all }.collect { (one, all) ->
            when (one) {
                is Outcome.Failure -> emit(one.error.toLoadPartial())

                is Outcome.Success -> when (all) {
                    is Outcome.Failure -> emit(all.error.toLoadPartial())

                    is Outcome.Success ->
                        if (personId != null && one.value == null) {
                            emit(PersonEditorPartial.Removed)
                        } else {
                            emit(PersonEditorPartial.Loaded(one.value, all.value.size, all.value.otherMe(personId)))
                        }
                }
            }
        }
    }

    private suspend fun Emit.save(current: PersonEditorState) {
        if (current.phase !is ScreenPhase.Content || !current.isEditable) return
        val form = current.form
        when {
            !current.isNameValid -> emit(PersonEditorPartial.Rejected(PersonEditorError.NameMissing))

            // "Me" is never hidden (owner, 2026-12-14): say so before asking anything.
            form.relation == Relation.Me && current.hidden ->
                emit(PersonEditorPartial.Rejected(PersonEditorError.HiddenMe))

            // At most one "Me": ask before the other one becomes "Someone I care for" (S580).
            form.relation == Relation.Me && current.otherMe != null ->
                emit(PersonEditorPartial.Asked(PersonEditorConfirm.ReplaceMe(current.otherMe)))

            else -> {
                emit(PersonEditorPartial.Working(PersonEditorWork.Saving))
                val details = PersonDetails(form.name, form.accent, form.shape, form.relation)
                val result = if (personId == null) {
                    when (val created = people.create(details)) {
                        is Outcome.Success -> Outcome.Success(Unit)
                        is Outcome.Failure -> created
                    }
                } else {
                    people.update(personId, details)
                }
                finishSave(result, form)
            }
        }
    }

    /**
     * The answered question: one repository transaction saves this person as "Me" and moves the old "Me". A person
     * hidden since the question was asked is refused by the repository, and [refusal] says so.
     */
    private suspend fun Emit.saveAsMe(current: PersonEditorState) {
        val answered = current.phase is ScreenPhase.Content && current.isEditable &&
            current.confirm is PersonEditorConfirm.ReplaceMe
        if (!answered || !current.isNameValid) return
        emit(PersonEditorPartial.Working(PersonEditorWork.Saving))
        val form = current.form
        val result = people.saveAsMe(personId, PersonDetails(form.name, form.accent, form.shape, form.relation))
        finishSave(result, form.copy(relation = Relation.Me))
    }

    private suspend fun Emit.finishSave(result: Outcome<Unit>, form: PersonForm) {
        when (result) {
            is Outcome.Success -> leave(navigation, opening)

            is Outcome.Failure -> {
                val refused = result.error == AppError.Invalid
                emit(if (refused) people.refusal(personId, form) else result.error.toSavePartial())
            }
        }
    }

    private suspend fun Emit.askDelete(current: PersonEditorState) {
        if (current.phase !is ScreenPhase.Content || current.personId == null || !current.isEditable) return
        if (current.canDelete) {
            emit(PersonEditorPartial.Asked(PersonEditorConfirm.DeletePerson))
        } else {
            emit(PersonEditorPartial.Rejected(PersonEditorError.LastPerson))
        }
    }

    /** Only after its question was answered (UI-11); the last person is never deleted (07-b9). */
    private suspend fun Emit.delete(current: PersonEditorState) {
        val id = current.personId
        val confirmed = current.phase is ScreenPhase.Content && current.isEditable &&
            current.confirm == PersonEditorConfirm.DeletePerson
        when {
            id == null || !confirmed -> Unit
            !current.canDelete -> emit(PersonEditorPartial.Rejected(PersonEditorError.LastPerson))
            else -> deleteConfirmed(id)
        }
    }

    private suspend fun Emit.deleteConfirmed(id: String) {
        emit(PersonEditorPartial.Working(PersonEditorWork.Deleting))
        when (val result = people.delete(id)) {
            is Outcome.Success -> leave(navigation, opening)

            is Outcome.Failure -> when (result.error) {
                // Already gone: the user's wish is done, so the editor closes as after a delete (S583).
                AppError.NotFound -> leave(navigation, opening)

                AppError.Invalid -> emit(PersonEditorPartial.Rejected(PersonEditorError.LastPerson))

                AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
                    emit(PersonEditorPartial.Rejected(PersonEditorError.DeleteFailed))
            }
        }
    }

    /** Decided by [backAction], the function the screen's back interceptor is enabled by (MVI-11, UI-12). */
    private suspend fun Emit.back(intent: PersonEditorIntent.Back, current: PersonEditorState) {
        when (current.backAction(intent.pendingInput)) {
            PersonEditorBack.Wait -> Unit
            PersonEditorBack.Ask -> emit(PersonEditorPartial.Asked(PersonEditorConfirm.DiscardChanges))
            PersonEditorBack.Leave -> leave(navigation, opening)
        }
    }
}

/** The name of the person who is "Me" besides this editor's own person, if any. */
private fun List<Person>.otherMe(personId: String?): String? =
    firstOrNull { it.relation == Relation.Me && it.id != personId }?.name

/** Every repository error while loading; a new error kind must be placed here (UI-16). */
private fun AppError.toLoadPartial(): PersonEditorPartial = when (this) {
    AppError.NotFound -> PersonEditorPartial.Removed

    AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        PersonEditorPartial.Failed(PersonEditorFailure.DidNotLoad)
}

/** Every repository error of a save: its own message each (UI-16); a new error kind must be placed here. */
private fun AppError.toSavePartial(): PersonEditorPartial = when (this) {
    AppError.NotFound -> PersonEditorPartial.Removed

    // `Invalid` is placed by `refused` before this, which reads why the people refused the save.
    AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        PersonEditorPartial.Rejected(PersonEditorError.SaveFailed)
}

/**
 * How each editor intent runs (MVI-12): a new load takes the place of the running one; field changes apply in the
 * order they were made; Save and the confirmed delete share one key, so only one write runs at a time; the questions
 * apply in order; and leaving runs once.
 */
internal fun personEditorPolicy(intent: PersonEditorIntent): IntentPolicy = when (intent) {
    PersonEditorIntent.Load -> IntentPolicy.Latest(LOAD_KEY)

    is PersonEditorIntent.NameChanged,
    is PersonEditorIntent.InputPending,
    is PersonEditorIntent.AccentChosen,
    is PersonEditorIntent.ShapeChosen,
    is PersonEditorIntent.RelationChosen,
    -> IntentPolicy.Ordered(FORM_KEY)

    PersonEditorIntent.Save,
    PersonEditorIntent.ConfirmReplaceMe,
    PersonEditorIntent.ConfirmDelete,
    -> IntentPolicy.Once(WRITE_KEY)

    PersonEditorIntent.AskDelete,
    PersonEditorIntent.DismissConfirm,
    PersonEditorIntent.DismissError,
    -> IntentPolicy.Ordered(CONFIRM_KEY)

    is PersonEditorIntent.Back, PersonEditorIntent.ConfirmDiscard -> IntentPolicy.Once(LEAVE_KEY)
}

/**
 * Why a save of [form] was refused with `Invalid` (UI-16). The name was checked before the write, so for "Me" it means
 * the stored people refused it: this person was hidden meanwhile ("Me" is never hidden), or another person became "Me"
 * after the form last heard, and then the question is asked again with who that is now. Read fresh, because the form's
 * own view may lag the write.
 */
private suspend fun PersonRepository.refusal(personId: String?, form: PersonForm): PersonEditorPartial {
    val saveFailed = PersonEditorPartial.Rejected(PersonEditorError.SaveFailed)
    if (form.relation != Relation.Me) return saveFailed
    val person = personId?.let { (observe(it).first() as? Outcome.Success)?.value }
    val otherMe = (observeVisible().first() as? Outcome.Success)?.value?.otherMe(personId)
    return when {
        person?.hidden == true -> PersonEditorPartial.Rejected(PersonEditorError.HiddenMe)
        otherMe != null -> PersonEditorPartial.AskedAgain(PersonEditorConfirm.ReplaceMe(otherMe))
        else -> saveFailed
    }
}

/**
 * The editor is done: it changes nothing from now on, then asks to leave as the editor numbered [opening], so no other
 * editor leaves in its place; covered, it leaves once it is on top (ADR 0004, addendum of 2026-12-22; S1043).
 */
private suspend fun Emit.leave(navigation: PeopleNavigation, opening: Int) {
    emit(Output.Partial(PersonEditorPartial.Left))
    navigation.closeEditor(opening)
}
