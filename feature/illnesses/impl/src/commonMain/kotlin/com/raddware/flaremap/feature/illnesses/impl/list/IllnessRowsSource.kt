package com.raddware.flaremap.feature.illnesses.impl.list

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.common.TimeZoneSource
import com.raddware.flaremap.core.data.checkin.CheckIn
import com.raddware.flaremap.core.data.checkin.CheckInRepository
import com.raddware.flaremap.core.data.checkin.CheckInRules
import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.MetricRepository
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.people.ActivePerson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Clock

/** The active person's illnesses as the list shows them: active ones in their order, then the archived ones. */
internal data class IllnessRows(val active: List<IllnessRow>, val archived: List<IllnessRow>)

/** Where the Illnesses list gets its rows. */
internal interface IllnessRowsSource {
    /**
     * The rows, then the rows again each time the person, an illness, a metric or today's entries change (KT-06), so
     * a check-in saved beside the list shows at once. Nobody active is no illness at all.
     */
    fun rows(): Flow<Outcome<IllnessRows>>
}

/**
 * The rows read from the repositories. Today is the local day of [clock] in the device's zone when the person's
 * illnesses are first read, so it does not move at midnight until the list loads again (`Retry` or reopening it;
 * S452). Today's value is the reading of each illness's first required scale metric that is not retired, in its one
 * entry of the day (D8b; owner, 2026-12-12, "Same as detail").
 */
@Single
internal class RepositoryIllnessRowsSource(
    private val activePerson: ActivePerson,
    private val illnesses: IllnessRepository,
    private val metrics: MetricRepository,
    private val checkIns: CheckInRepository,
    private val clock: Clock,
    private val zones: TimeZoneSource,
) : IllnessRowsSource {
    override fun rows(): Flow<Outcome<IllnessRows>> = activePerson.observe().switchLatest { person ->
        when (person) {
            is Outcome.Failure -> flowOf(person)

            is Outcome.Success -> person.value?.let { personRows(it.id) }
                ?: flowOf(Outcome.Success(IllnessRows(emptyList(), emptyList())))
        }
    }

    private fun personRows(personId: String): Flow<Outcome<IllnessRows>> {
        val today = CheckInRules.localDay(clock.now(), zones.zoneId())
            ?: return flowOf(Outcome.Failure(AppError.Unexpected))
        val active = illnesses.observeActive(personId)
        val lists = combine(active, illnesses.observeArchived(personId)) { shown, archived -> shown to archived }
        return lists.switchLatest { (active, archived) ->
            when {
                active is Outcome.Failure -> flowOf(active)

                archived is Outcome.Failure -> flowOf(archived)

                active is Outcome.Success && archived is Outcome.Success ->
                    withToday(personId, today, active.value, archived.value)

                else -> flowOf(Outcome.Failure(AppError.Unexpected))
            }
        }
    }

    private fun withToday(
        personId: String,
        today: Long,
        active: List<Illness>,
        archived: List<Illness>,
    ): Flow<Outcome<IllnessRows>> =
        combine(checkIns.observeDay(personId, today), levelMetrics(active + archived)) { day, levels ->
            when {
                day is Outcome.Failure -> day

                levels is Outcome.Failure -> levels

                day is Outcome.Success && levels is Outcome.Success -> {
                    val row = { illness: Illness -> illness.toRow(todayValue(illness.id, day.value, levels.value)) }
                    Outcome.Success(IllnessRows(active.map(row), archived.map(row)))
                }

                else -> Outcome.Failure(AppError.Unexpected)
            }
        }

    /** Each illness's level metric id, or `null` for an illness without one. */
    private fun levelMetrics(all: List<Illness>): Flow<Outcome<Map<String, String?>>> {
        if (all.isEmpty()) return flowOf(Outcome.Success(emptyMap()))
        val perIllness = all.map { illness ->
            metrics.observeActive(illness.id).map { outcome -> outcome to illness.id }
        }
        return combine(perIllness) { pairs ->
            val failure = pairs.firstNotNullOfOrNull { (outcome, _) -> outcome as? Outcome.Failure }
            failure ?: Outcome.Success(
                pairs.associate { (outcome, illnessId) ->
                    illnessId to (outcome as? Outcome.Success)?.value?.levelMetricId()
                },
            )
        }
    }
}

/** The illness's level metric: its first required scale metric (the list is active ones, in order). */
private fun List<Metric>.levelMetricId(): String? =
    firstOrNull { it.type == MetricType.Scale && it.required && !it.isRetired }?.id

/** [illnessId]'s value in [day]'s sheets, with [levels] naming each illness's level metric. */
private fun todayValue(illnessId: String, day: List<CheckIn>, levels: Map<String, String?>): TodayValue {
    val entry = day.flatMap { it.entries }.firstOrNull { it.illnessId == illnessId } ?: return TodayValue.NoEntry
    val metricId = levels[illnessId] ?: return TodayValue.NoValue
    val number = entry.readings.firstOrNull { it.metricId == metricId }?.value as? ReadingValue.Number
    return when {
        number == null -> TodayValue.NoValue
        number.band -> TodayValue.Band(number.value.toInt())
        else -> TodayValue.Level(number.value.toInt())
    }
}

private fun Illness.toRow(today: TodayValue) = IllnessRow(id, name, accent, shape, today)

/**
 * Collects the flow [transform] gives for each value of this one, ending the earlier one when a newer value comes, as
 * `flatMapLatest` does without its experimental opt-in (KT-02).
 */
private fun <T, R> Flow<T>.switchLatest(transform: (T) -> Flow<R>): Flow<R> = channelFlow {
    collectLatest { value -> transform(value).collect { send(it) } }
}
