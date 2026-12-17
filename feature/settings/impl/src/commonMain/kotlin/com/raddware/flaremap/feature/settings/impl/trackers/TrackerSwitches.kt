package com.raddware.flaremap.feature.settings.impl.trackers

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.trackers.TrackerDefinitionRepository
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.data.trackers.TrackerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.transformWhile
import org.koin.core.annotation.Single

/** Where Trackers gets what it shows: the offered trackers and the active person's switches. */
internal interface TrackerSwitches {
    /**
     * The offered trackers with the active person's switches, again for each change of either or of the active person.
     * A failed read, or nobody to show (`AppError.NotFound`), is a failure that ends that person's stream; the next
     * active person starts a new one.
     */
    fun observe(): Flow<Outcome<TrackersValues>>
}

/** The switches read from the repositories, the offered trackers in the order of the definition file (SPEC B4). */
@Single
internal class RepositoryTrackerSwitches(
    private val activePerson: ActivePerson,
    private val trackers: TrackerRepository,
    private val definitions: TrackerDefinitionRepository,
) : TrackerSwitches {
    override fun observe(): Flow<Outcome<TrackersValues>> = channelFlow {
        val offered = when (val read = definitions.definitions()) {
            is Outcome.Success -> read.value.map { it.key }

            is Outcome.Failure -> {
                send(Outcome.Failure(read.error))
                return@channelFlow
            }
        }
        activePerson.observe().collectLatest { outcome ->
            when (outcome) {
                is Outcome.Failure -> send(Outcome.Failure(outcome.error))

                is Outcome.Success -> {
                    val person = outcome.value
                    if (person == null) {
                        send(Outcome.Failure(AppError.NotFound))
                    } else {
                        switches(TrackersPerson(person.id, person.name), offered).collect { send(it) }
                    }
                }
            }
        }
    }

    private fun switches(person: TrackersPerson, offered: List<TrackerKey>): Flow<Outcome<TrackersValues>> =
        trackers.observeEnabled(person.id).transformWhile { outcome ->
            when (outcome) {
                is Outcome.Success -> {
                    val on = outcome.value.mapNotNull { stored -> offered.firstOrNull { it.storedName == stored } }
                    emit(Outcome.Success(TrackersValues(person, offered, on.toSet())))
                }

                is Outcome.Failure -> emit(Outcome.Failure(outcome.error))
            }
            outcome is Outcome.Success
        }
}
