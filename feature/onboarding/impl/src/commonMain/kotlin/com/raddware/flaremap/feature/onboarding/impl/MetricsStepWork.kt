package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.EditedMetric
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricRepository
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.people.ActivePerson
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Factory

/**
 * The metrics step's reads and writes (ADR 0014, decision 2): it shows each stored illness that has metrics, and
 * "Next" saves each illness whose "Required" switches changed, then the marker. "Skip" writes nothing.
 */
@Factory
internal class MetricsStepWork(
    private val illnesses: IllnessRepository,
    private val metrics: MetricRepository,
    private val activePerson: ActivePerson,
) : OnboardingStepWork {
    /** The person's stored illnesses that have active metrics, in their order; none with nobody. */
    suspend fun read(): Outcome<MetricsAnswer> = when (val person = activePerson.observe().first()) {
        is Outcome.Failure -> person
        is Outcome.Success -> person.value?.let { groupsOf(it.id) } ?: Outcome.Success(MetricsAnswer())
    }

    private suspend fun groupsOf(personId: String): Outcome<MetricsAnswer> =
        when (val active = illnesses.observeActive(personId).first()) {
            is Outcome.Failure -> active
            is Outcome.Success -> groupsOf(active.value)
        }

    private suspend fun groupsOf(active: List<Illness>): Outcome<MetricsAnswer> {
        val groups = mutableListOf<MetricGroup>()
        for (illness in active) {
            when (val read = metrics.observeActive(illness.id).first()) {
                is Outcome.Failure -> return read
                is Outcome.Success -> if (read.value.isNotEmpty()) groups += MetricGroup(illness, read.value)
            }
        }
        return Outcome.Success(MetricsAnswer(groups))
    }

    override suspend fun <T> next(state: () -> OnboardingState, marker: suspend () -> Outcome<T>): Outcome<T> {
        for (group in state().answers.metrics.groups) {
            val saved = save(group)
            if (saved is Outcome.Failure) return saved
        }
        return marker()
    }

    /** Saves [group]'s illness if a switch differs from what is stored; its other metrics are saved as they are. */
    private suspend fun save(group: MetricGroup): Outcome<Unit> =
        when (val read = metrics.observeActive(group.illness.id).first()) {
            is Outcome.Failure -> read
            is Outcome.Success -> saveIfChanged(group, read.value)
        }

    private suspend fun saveIfChanged(group: MetricGroup, stored: List<Metric>): Outcome<Unit> {
        val required = group.metrics.associate { it.id to it.required }
        if (stored.all { required[it.id] ?: it.required == it.required }) return Outcome.Success(Unit)
        val edited = stored.map { EditedMetric(it.id, it.details().copy(required = required[it.id] ?: it.required)) }
        val illness = group.illness
        val details = IllnessDetails(illness.name, illness.accent, illness.shape)
        return when (val save = illnesses.saveEdits(illness.id, details, edited)) {
            is Outcome.Failure -> save

            is Outcome.Success -> when (save.value) {
                is MetricSave.Saved -> Outcome.Success(Unit)

                // The names are the stored ones, which never repeat; a refusal is not expected.
                is MetricSave.NameTaken -> Outcome.Failure(AppError.Invalid)
            }
        }
    }
}

private fun Metric.details() = MetricDetails(type, name, required, direction, unit)
