package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.EditedMetric
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.onboarding.OnboardingIllnesses
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.reminders.EveningTimeRepository
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.data.sleep.WorkDaysRepository
import com.raddware.flaremap.core.data.trackers.TrackerRepository

/**
 * The repositories the steps write through, whose writes fail with [failure] while it is set and whose reads never do.
 * The answers are read again after every move, so a fake whose reads fail too would keep the step even if a step
 * swallowed its failed write.
 */
internal class FailingWrites(
    realPeople: PersonRepository,
    realIllnesses: IllnessRepository,
    realRemoval: OnboardingIllnesses,
    realTrackers: TrackerRepository,
    realWorkDays: WorkDaysRepository,
    realEvening: EveningTimeRepository,
) {
    var failure: AppError? = null

    private suspend fun <T> written(write: suspend () -> Outcome<T>): Outcome<T> =
        failure?.let { Outcome.Failure(it) } ?: write()

    val people: PersonRepository = object : PersonRepository by realPeople {
        override suspend fun create(details: PersonDetails): Outcome<Person> = written { realPeople.create(details) }

        override suspend fun update(personId: String, details: PersonDetails): Outcome<Unit> =
            written { realPeople.update(personId, details) }

        override suspend fun saveAsMe(personId: String?, details: PersonDetails): Outcome<Unit> =
            written { realPeople.saveAsMe(personId, details) }
    }

    val illnesses: IllnessRepository = object : IllnessRepository by realIllnesses {
        override suspend fun create(
            personId: String,
            details: IllnessDetails,
            metrics: List<MetricDetails>,
            templateKey: String?,
        ): Outcome<MetricSave<Illness>> = written { realIllnesses.create(personId, details, metrics, templateKey) }

        override suspend fun update(illnessId: String, details: IllnessDetails): Outcome<Unit> =
            written { realIllnesses.update(illnessId, details) }

        override suspend fun saveEdits(
            illnessId: String,
            details: IllnessDetails,
            metrics: List<EditedMetric>,
        ): Outcome<MetricSave<Unit>> = written { realIllnesses.saveEdits(illnessId, details, metrics) }
    }

    val removal: OnboardingIllnesses = object : OnboardingIllnesses {
        override suspend fun remove(illnessId: String): Outcome<Unit> = written { realRemoval.remove(illnessId) }
    }

    val trackers: TrackerRepository = object : TrackerRepository by realTrackers {
        override suspend fun replaceEnabled(personId: String, trackerKeys: Set<String>): Outcome<Unit> =
            written { realTrackers.replaceEnabled(personId, trackerKeys) }
    }

    val workDays: WorkDaysRepository = object : WorkDaysRepository by realWorkDays {
        override suspend fun set(personId: String, workDays: Set<Weekday>): Outcome<Unit> =
            written { realWorkDays.set(personId, workDays) }
    }

    val evening: EveningTimeRepository = object : EveningTimeRepository by realEvening {
        override suspend fun set(personId: String, minuteOfDay: Int?): Outcome<Unit> =
            written { realEvening.set(personId, minuteOfDay) }
    }
}
