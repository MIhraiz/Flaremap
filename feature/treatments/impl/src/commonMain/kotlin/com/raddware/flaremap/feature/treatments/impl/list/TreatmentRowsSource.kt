package com.raddware.flaremap.feature.treatments.impl.list

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.LocalToday
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.treatments.Treatment
import com.raddware.flaremap.core.data.treatments.TreatmentRepository
import com.raddware.flaremap.core.data.treatments.TreatmentRules
import com.raddware.flaremap.feature.treatments.impl.switchLatest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import org.koin.core.annotation.Single

/** Where the treatments list gets its rows. */
internal interface TreatmentRowsSource {
    /**
     * The rows by name, then the rows again each time the day, the person, a treatment or an illness changes (KT-06).
     * Nobody active is no treatment at all.
     */
    fun rows(): Flow<Outcome<List<TreatmentRow>>>
}

/** The rows read from the repositories on the day [today] gives, read again when it changes. */
@Single
internal class RepositoryTreatmentRowsSource(
    private val activePerson: ActivePerson,
    private val treatments: TreatmentRepository,
    private val illnesses: IllnessRepository,
    private val today: LocalToday,
) : TreatmentRowsSource {
    override fun rows(): Flow<Outcome<List<TreatmentRow>>> = today.days().switchLatest { day ->
        if (day == null) {
            flowOf(Outcome.Failure(AppError.Unexpected))
        } else {
            activePerson.observe().switchLatest { person ->
                when (person) {
                    is Outcome.Failure -> flowOf(person)

                    is Outcome.Success -> person.value?.let { personRows(it.id, day) }
                        ?: flowOf(Outcome.Success(emptyList()))
                }
            }
        }
    }

    private fun personRows(personId: String, today: Long): Flow<Outcome<List<TreatmentRow>>> = combine(
        treatments.observe(personId),
        illnesses.observeActive(personId),
        illnesses.observeArchived(personId),
    ) { own, active, archived ->
        when {
            own is Outcome.Failure -> own

            active is Outcome.Failure -> active

            archived is Outcome.Failure -> archived

            own is Outcome.Success && active is Outcome.Success && archived is Outcome.Success ->
                Outcome.Success(own.value.map { it.toRow(today, active.value + archived.value) })

            else -> Outcome.Failure(AppError.Unexpected)
        }
    }
}

/** The row on local day [today]; [all] are the person's illnesses in the order the row names its own. */
private fun Treatment.toRow(today: Long, all: List<Illness>) = TreatmentRow(
    id = id,
    name = name,
    kind = kind,
    asNeeded = asNeeded,
    times = times,
    stopped = stopDay?.let { today > it } == true,
    canLog = asNeeded && TreatmentRules.runsOn(this, today),
    illnesses = all.filter { it.id in illnessIds }.map { LinkedIllness(it.name, it.accent, it.shape) },
)
