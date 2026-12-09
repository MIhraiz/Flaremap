package com.raddware.flaremap.core.data.sleep

import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.illnesses.IllnessFixture
import com.raddware.flaremap.core.data.illnesses.fixture
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import kotlinx.coroutines.test.TestScope
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Local day 100 (1970-04-11, a Saturday): the day the sleep tests are "today". */
internal const val TODAY: Long = 100

/** The instant [hour]:[minute] UTC of local day [day] (days since 1970-01-01). */
internal fun utc(day: Long, hour: Int, minute: Int = 0): Instant =
    Instant.fromEpochMilliseconds(0) + day.days + hour.hours + minute.minutes

/** A night in UTC that ends on [wakeDay] at [wakeHour]:[wakeMinute] after [hours] hours in bed. */
internal fun night(wakeDay: Long, hours: Int = 8, wakeHour: Int = 7, wakeMinute: Int = 0): NightDetails {
    val wake = utc(wakeDay, wakeHour, wakeMinute)
    return NightDetails(bed = wake - hours.hours, wake = wake, zoneId = "UTC")
}

/** The real sleep repositories over one database, with the people `Sam` and `Alex` made. */
internal class SleepFixture(
    val database: AppDatabase,
    val people: IllnessFixture,
    val sleep: RoomSleepRepository,
    val workDays: RoomWorkDaysRepository,
)

internal fun TestScope.sleepFixture(database: AppDatabase, f: IllnessFixture): SleepFixture {
    val scope = applicationScope()
    f.clock.now = utc(TODAY, 12)
    return SleepFixture(
        database,
        f,
        RoomSleepRepository(
            database.sleepDao(),
            database.personSettingDao(),
            SequentialIdGenerator("s"),
            f.clock,
            scope,
        ),
        RoomWorkDaysRepository(database.personSettingDao(), scope),
    )
}

internal fun withSleep(block: suspend TestScope.(SleepFixture) -> Unit) = withDatabase { database ->
    block(sleepFixture(database, fixture(database)))
}

/** Monday to Friday. */
internal val WEEKDAYS: Set<Weekday> =
    setOf(Weekday.Monday, Weekday.Tuesday, Weekday.Wednesday, Weekday.Thursday, Weekday.Friday)
