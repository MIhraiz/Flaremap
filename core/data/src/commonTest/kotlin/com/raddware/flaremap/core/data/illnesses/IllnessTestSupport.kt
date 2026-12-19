package com.raddware.flaremap.core.data.illnesses

import androidx.room3.useReaderConnection
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.people.ALEX
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.RoomPersonRepository
import com.raddware.flaremap.core.data.people.SAM
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.test.TestScope
import kotlin.time.Instant

internal val ECZEMA = IllnessDetails("Eczema", Accent.Rose, IdentityShape.Arch)
internal val ITCH = MetricDetails(MetricType.Scale, "Itch", true, MetricDirection.Lower, null)
internal val FLARE_TODAY = MetricDetails(MetricType.YesNo, "Flare today", false, MetricDirection.None, null)
internal val PUFFS = MetricDetails(MetricType.Count, "Rescue inhaler", true, MetricDirection.Lower, "puffs")

internal val START: Instant = Instant.fromEpochMilliseconds(1_000)

/** The repositories over one real database, with ids `i1`, `i2` and so on and the people `Sam` and `Alex` made. */
internal class IllnessFixture(
    val clock: TestClock,
    val illnesses: RoomIllnessRepository,
    val metrics: RoomMetricRepository,
    val sam: Person,
    val alex: Person,
    val people: RoomPersonRepository,
)

internal suspend fun TestScope.fixture(database: AppDatabase): IllnessFixture {
    val clock = TestClock(START)
    val scope = applicationScope()
    val people =
        RoomPersonRepository(database.personDao(), database.personEditDao(), SequentialIdGenerator("p"), clock, scope)
    val ids = SequentialIdGenerator("i")
    return IllnessFixture(
        clock = clock,
        illnesses = RoomIllnessRepository(database.illnessDao(), database.metricDao(), ids, clock, scope),
        metrics = RoomMetricRepository(database.metricDao(), ids, clock, scope),
        sam = people.create(SAM).value(),
        alex = people.create(ALEX).value(),
        people = people,
    )
}

/** The person id of each metric of [illnessId], by metric id. */
internal suspend fun AppDatabase.metricOwners(illnessId: String): List<String> = useReaderConnection { connection ->
    connection.usePrepared("SELECT person_id FROM metric WHERE illness_id = '$illnessId' ORDER BY id") { statement ->
        buildList { while (statement.step()) add(statement.getText(0)) }
    }
}

/** The ids in [table] (`illness` or `metric`), by id. */
internal suspend fun AppDatabase.ids(table: String): List<String> = useReaderConnection { connection ->
    connection.usePrepared("SELECT id FROM $table ORDER BY id") { statement ->
        buildList { while (statement.step()) add(statement.getText(0)) }
    }
}

/** The number of rows in [table]. */
internal suspend fun AppDatabase.count(table: String): Int = useReaderConnection { connection ->
    connection.usePrepared("SELECT COUNT(*) FROM $table") { statement ->
        statement.step()
        statement.getLong(0).toInt()
    }
}

/** The `person_id` of each row of [table], in row order. */
internal suspend fun AppDatabase.persons(table: String): List<String> = useReaderConnection { connection ->
    connection.usePrepared("SELECT person_id FROM $table ORDER BY rowid") { statement ->
        buildList { while (statement.step()) add(statement.getText(0)) }
    }
}

/** What a save stored; fails the test on a failure or a refused name. */
internal fun <T> Outcome<MetricSave<T>>.saved(): T = when (val result = value()) {
    is MetricSave.Saved -> result.value
    is MetricSave.NameTaken -> error("expected a save, got $result")
}
