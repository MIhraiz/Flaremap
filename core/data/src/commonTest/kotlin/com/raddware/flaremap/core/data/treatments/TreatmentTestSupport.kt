package com.raddware.flaremap.core.data.treatments

import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.illnesses.IllnessFixture
import com.raddware.flaremap.core.data.illnesses.fixture
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.data.sleep.TODAY
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.data.sleep.utc
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import kotlinx.coroutines.test.TestScope

internal const val MORNING = 8 * 60
internal const val EVENING = 20 * 60

/** A cream twice a day on every day from ten days ago, with no reminder and no illness. */
internal fun cream(
    times: List<Int> = listOf(MORNING, EVENING),
    weekdays: Set<Weekday> = Weekday.entries.toSet(),
    startDay: Long = TODAY - 10,
) = TreatmentDetails("Cream", TreatmentKind.Cream, "Thin layer", false, times, weekdays, startDay)

internal fun asNeeded(name: String = "Inhaler") =
    TreatmentDetails(name, TreatmentKind.Med, null, true, emptyList(), emptySet(), TODAY - 10)

/** The real treatment repository over one database, with `Sam` and `Alex` made and "now" at noon of [TODAY]. */
internal class TreatmentFixture(
    val database: AppDatabase,
    val people: IllnessFixture,
    val treatments: RoomTreatmentRepository,
)

internal fun TestScope.treatmentFixture(database: AppDatabase, f: IllnessFixture): TreatmentFixture {
    f.clock.now = utc(TODAY, 12)
    return TreatmentFixture(
        database,
        f,
        RoomTreatmentRepository(database.treatmentDao(), SequentialIdGenerator("t"), f.clock, applicationScope()),
    )
}

internal fun withTreatments(block: suspend TestScope.(TreatmentFixture) -> Unit) = withDatabase { database ->
    block(treatmentFixture(database, fixture(database)))
}
