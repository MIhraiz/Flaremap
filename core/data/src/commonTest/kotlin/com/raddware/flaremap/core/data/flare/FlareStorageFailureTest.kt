package com.raddware.flaremap.core.data.flare

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.sqliteFailure
import com.raddware.flaremap.core.data.sleep.TODAY
import com.raddware.flaremap.core.data.sleep.utc
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FlareStorageFailureTest {
    private val storage = Outcome.Failure(AppError.Storage)

    private class Repositories(
        val flares: RoomFlareRepository,
        val settings: RoomFlareSettingsRepository,
        val insights: RoomInsightSeenRepository,
    )

    private fun TestScope.repositories(failure: () -> Nothing): Repositories {
        val dao = FailingFlareDao(failure)
        val clock = TestClock(utc(TODAY, 12))
        val scope = applicationScope()
        val detection = EpisodeDetection(dao, SequentialIdGenerator("e"), clock)
        return Repositories(
            RoomFlareRepository(dao, detection, SequentialIdGenerator("x"), clock, scope),
            RoomFlareSettingsRepository(dao, detection, clock, scope),
            RoomInsightSeenRepository(dao, scope),
        )
    }

    @Test
    fun aStorageFailureIsAStorageError() = runTest {
        val r = repositories { sqliteFailure() }

        assertEquals(storage, r.flares.enterMode("i1", ModeSource.Manual))
        assertEquals(storage, r.flares.leaveMode("i1"))
        assertEquals(storage, r.flares.markEpisode("i1", 1, 2, "UTC"))
        assertEquals(storage, r.flares.editEpisode("e1", 1, 2, "UTC"))
        assertEquals(storage, r.flares.deleteEpisode("e1", "UTC"))
        assertEquals(storage, r.flares.exclude("i1", 1, 2, "UTC"))
        assertEquals(storage, r.flares.removeExclusion("x1", "UTC"))
        assertEquals(storage, r.settings.set("i1", FlareSettings(threshold = 5.0), "UTC"))
        assertEquals(storage, r.settings.effective("i1", "UTC"))
        assertEquals(storage, r.insights.claim("p1", "rule", "finding", TODAY))
        assertEquals(listOf<Outcome<List<FlareMode>>>(storage), r.flares.observeModes("p1").toList())
        assertEquals(listOf<Outcome<List<Episode>>>(storage), r.flares.observeEpisodes("p1", "i1").toList())
        assertEquals(listOf<Outcome<List<Exclusion>>>(storage), r.flares.observeExclusions("p1", "i1").toList())
        assertEquals(listOf<Outcome<FlareSettings>>(storage), r.settings.observe("i1").toList())
    }

    @Test
    fun anythingElseIsNotCaught() = runTest {
        val r = repositories { error("a bug") }

        assertFailsWith<IllegalStateException> { r.flares.enterMode("i1", ModeSource.Manual) }
        assertFailsWith<IllegalStateException> { r.settings.effective("i1", "UTC") }
        assertFailsWith<IllegalStateException> { r.insights.claim("p1", "rule", "finding", TODAY) }
    }
}
