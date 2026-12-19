package com.raddware.flaremap.core.data.flare

import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.checkin.CheckIn
import com.raddware.flaremap.core.data.checkin.CheckInDetails
import com.raddware.flaremap.core.data.checkin.EntryDetails
import com.raddware.flaremap.core.data.checkin.EntrySource
import com.raddware.flaremap.core.data.checkin.MetricReading
import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.checkin.RoomCheckInRepository
import com.raddware.flaremap.core.data.checkin.RoomTransactionRunner
import com.raddware.flaremap.core.data.checkin.saved
import com.raddware.flaremap.core.data.illnesses.ECZEMA
import com.raddware.flaremap.core.data.illnesses.ITCH
import com.raddware.flaremap.core.data.illnesses.IllnessFixture
import com.raddware.flaremap.core.data.illnesses.fixture
import com.raddware.flaremap.core.data.illnesses.saved
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.data.sleep.TODAY
import com.raddware.flaremap.core.data.sleep.utc
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope

/** The real repositories of one fixture. */
internal class FlareRepositories(
    val checkIns: RoomCheckInRepository,
    val flares: RoomFlareRepository,
    val settings: RoomFlareSettingsRepository,
    val insights: RoomInsightSeenRepository,
)

/** The real check-in and flare repositories over one database; today is local day [TODAY], noon UTC. */
internal class FlareFixture(
    val database: AppDatabase,
    val people: IllnessFixture,
    val illnessId: String,
    val itchId: String,
    private val repositories: FlareRepositories,
) {
    val checkIns get() = repositories.checkIns
    val flares get() = repositories.flares
    val settings get() = repositories.settings
    val insights get() = repositories.insights

    /** Logs [level] of itch on local [day], a band when [band]; returns the saved sheet. */
    suspend fun log(day: Long, level: Double, band: Boolean = false): CheckIn =
        checkIns.create(people.sam.id, sheet(day, level, band)).saved()

    fun sheet(day: Long, level: Double, band: Boolean = false) = CheckInDetails(
        time = utc(day, 9),
        zoneId = "UTC",
        note = null,
        travel = false,
        stress = false,
        entries = listOf(
            EntryDetails(
                illnessId,
                EntrySource.Sheet,
                listOf(MetricReading(itchId, ReadingValue.Number(level, band))),
            ),
        ),
    )

    suspend fun episodes(): List<Episode> = flares.observeEpisodes(people.sam.id, illnessId).first().value()
}

internal suspend fun TestScope.flareFixture(database: AppDatabase): FlareFixture {
    val f = fixture(database)
    f.clock.now = utc(TODAY, 12)
    val scope = applicationScope()
    val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH)).saved()
    val itch = f.metrics.observeActive(illness.id).first().value().single().id
    val ids = SequentialIdGenerator("e")
    val detection = EpisodeDetection(database.flareDao(), ids, f.clock)
    val repositories = FlareRepositories(
        checkIns = RoomCheckInRepository(
            database.checkInDao(),
            SequentialIdGenerator("c"),
            f.clock,
            scope,
            detection,
            RoomTransactionRunner(database),
        ),
        flares = RoomFlareRepository(database.flareDao(), detection, SequentialIdGenerator("x"), f.clock, scope),
        settings = RoomFlareSettingsRepository(database.flareDao(), detection, f.clock, scope),
        insights = RoomInsightSeenRepository(database.flareDao(), scope),
    )
    return FlareFixture(database, f, illness.id, itch, repositories)
}

internal fun withFlare(block: suspend TestScope.(FlareFixture) -> Unit) = withDatabase { database ->
    block(flareFixture(database))
}
