package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.illnesses.TemplateRepository
import com.raddware.flaremap.core.data.onboarding.OnboardingIllnesses
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Factory

/**
 * The illnesses step's reads and writes (ADR 0014, decision 2). "Next" makes the person's stored illnesses match the
 * ticks: a ticked template the person does not have is created with its metrics; "Other" is created with its name
 * alone, or renamed (S925); an illness no longer ticked is removed under the data layer's guard (S926). Then the
 * marker. "Skip" writes nothing.
 */
@Factory
internal class IllnessesStepWork(
    private val illnesses: IllnessRepository,
    private val removal: OnboardingIllnesses,
    private val activePerson: ActivePerson,
    private val templates: TemplateRepository,
    private val languages: LanguageSource,
) : OnboardingStepWork {
    /** The templates in the app's language, with the person's stored illnesses ticked; nothing ticked with nobody. */
    suspend fun read(): Outcome<IllnessesAnswer> {
        val offered = when (val read = templates.templates(languages.language.value)) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }
        return when (val stored = stored()) {
            is Outcome.Failure -> stored
            is Outcome.Success -> Outcome.Success(answerOf(offered, stored.value))
        }
    }

    override suspend fun <T> next(state: () -> OnboardingState, marker: suspend () -> Outcome<T>): Outcome<T> =
        when (val found = activeOfPerson()) {
            is Outcome.Failure -> found

            is Outcome.Success -> {
                val (personId, active) = found.value
                when (val saved = reconcile(personId, state().answers.illnesses, active)) {
                    is Outcome.Failure -> saved
                    is Outcome.Success -> marker()
                }
            }
        }

    /** The person being set up and their active illnesses; the name step has stored the person by now. */
    private suspend fun activeOfPerson(): Outcome<Pair<String, List<Illness>>> =
        when (val person = activePerson.observe().first()) {
            is Outcome.Failure -> person

            is Outcome.Success -> when (val id = person.value?.id) {
                null -> Outcome.Failure(AppError.Invalid)

                else -> when (val read = illnesses.observeActive(id).first()) {
                    is Outcome.Failure -> read
                    is Outcome.Success -> Outcome.Success(id to read.value)
                }
            }
        }

    /** The stored illnesses of the person being set up; none with nobody. */
    private suspend fun stored(): Outcome<List<Illness>> = when (val person = activePerson.observe().first()) {
        is Outcome.Failure -> person

        is Outcome.Success -> person.value?.let { illnesses.observeActive(it.id).first() }
            ?: Outcome.Success(emptyList())
    }

    private suspend fun reconcile(personId: String, answer: IllnessesAnswer, active: List<Illness>): Outcome<Unit> {
        val other = active.firstOrNull { it.templateKey == null }
        val gone =
            active.filter { if (it.templateKey == null) !answer.otherTicked else it.templateKey !in answer.ticked }
        // The removed give their colours back to the illnesses created after them.
        val accents = Accents(taken = (active - gone.toSet()).map { it.accent })
        val writes = buildList<suspend () -> Outcome<Unit>> {
            gone.forEach { illness -> add { removal.remove(illness.id) } }
            answer.offered.filter { it.key in answer.ticked && active.none { ill -> ill.templateKey == it.key } }
                .forEach { template -> add { create(personId, template, accents.next()) } }
            if (answer.otherTicked) add { saveOther(personId, other, answer.otherName, accents) }
        }
        for (write in writes) {
            val done = write()
            if (done is Outcome.Failure) return done
        }
        return Outcome.Success(Unit)
    }

    /** A ticked template the person does not have, with its metrics and key. */
    private suspend fun create(personId: String, template: IllnessTemplate, accent: Accent): Outcome<Unit> {
        val details = IllnessDetails(template.name, accent, IdentityShape.entries.first())
        return saved(illnesses.create(personId, details, template.metrics, template.key))
    }

    /** "Other": created with its name alone, no template and no metrics, or the stored one renamed. */
    private suspend fun saveOther(personId: String, stored: Illness?, name: String, accents: Accents): Outcome<Unit> =
        when {
            stored == null -> {
                val details = IllnessDetails(name, accents.next(), IdentityShape.entries.first())
                saved(illnesses.create(personId, details))
            }

            stored.name == name.trim() -> Outcome.Success(Unit)

            else -> illnesses.update(stored.id, IllnessDetails(name, stored.accent, stored.shape))
        }

    private fun <T> saved(save: Outcome<MetricSave<T>>): Outcome<Unit> = when (save) {
        is Outcome.Failure -> save

        is Outcome.Success -> when (save.value) {
            is MetricSave.Saved -> Outcome.Success(Unit)

            // A template's metrics never repeat a name; a refusal is not expected.
            is MetricSave.NameTaken -> Outcome.Failure(AppError.Invalid)
        }
    }
}

/** The step's answer from what is stored: the templates the person has ticked, and the stored "Other". */
private fun answerOf(offered: List<IllnessTemplate>, stored: List<Illness>): IllnessesAnswer {
    val other = stored.firstOrNull { it.templateKey == null }
    return IllnessesAnswer(
        offered = offered,
        ticked = stored.mapNotNull { it.templateKey }.filter { key -> offered.any { it.key == key } }.toSet(),
        otherTicked = other != null,
        otherName = other?.name.orEmpty(),
        otherId = other?.id,
    )
}

/**
 * The colours of the illnesses being created, one after another: each the first in the palette's order that no
 * illness of the person has; once every colour is taken, the colours again in order (S913).
 */
private class Accents(taken: List<Accent>) {
    private val taken = taken.toMutableList()

    fun next(): Accent {
        val accent = Accent.entries.firstOrNull { it !in taken } ?: Accent.entries[taken.size % Accent.entries.size]
        taken += accent
        return accent
    }
}
