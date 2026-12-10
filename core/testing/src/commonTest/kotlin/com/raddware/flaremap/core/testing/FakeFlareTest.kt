package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.flare.Episode
import com.raddware.flaremap.core.data.flare.EpisodeSave
import com.raddware.flaremap.core.data.flare.EpisodeSource
import com.raddware.flaremap.core.data.flare.ExclusionSave
import com.raddware.flaremap.core.data.flare.FlareSettings
import com.raddware.flaremap.core.data.flare.InsightClaim
import com.raddware.flaremap.core.data.flare.ModeSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class FakeFlareTest {
    private val flares = FakeFlareRepository(TestClock())
    private val settings = FakeFlareSettingsRepository()
    private val insights = FakeInsightSeenRepository()

    private fun detected(id: String, start: Long, end: Long?) =
        Episode(id, "p1", "i1", start, end, 8.0, EpisodeSource.Detected, startEdited = false, endEdited = false)

    @Test
    fun anUnknownIllnessIsNotFound() = runTest {
        assertEquals(Outcome.Failure(AppError.NotFound), flares.enterMode("i1", ModeSource.Manual))
        assertEquals(Outcome.Failure(AppError.NotFound), flares.markEpisode("i1", 1, 2, "UTC"))
    }

    @Test
    fun flareModeIsKeptOnceAndLeavingKeepsTheEpisode() = runTest {
        val flares = FakeFlareRepository(TestClock(), detected = listOf(detected("e1", 10, null)))

        val first = flares.enterMode("i1", ModeSource.Suggested)
        assertEquals(first, flares.enterMode("i1", ModeSource.Manual))
        flares.leaveMode("i1")

        assertTrue(flares.observeModes("p1").first().let { (it as Outcome.Success).value.isEmpty() })
        assertEquals(1, flares.episodes.size)
    }

    @Test
    fun anEditedEdgePinsTheEpisodeAndOverlapsAreRefused() = runTest {
        val flares = FakeFlareRepository(TestClock(), detected = listOf(detected("e1", 10, 12)))

        val saved = flares.editEpisode("e1", 9, 12, "UTC")
        val marked = flares.markEpisode("i1", 12, 14, "UTC")

        assertEquals(true, ((saved as Outcome.Success).value as EpisodeSave.Saved).episode.startEdited)
        assertIs<EpisodeSave.OverlapsEpisode>((marked as Outcome.Success).value)
    }

    @Test
    fun excludingDropsDetectedEpisodesButNotPinnedOnes() = runTest {
        val known = FakeFlareRepository(TestClock(), detected = listOf(detected("e1", 10, 12)))
        val pinned = known.markEpisode("i1", 20, 22, "UTC")
        assertIs<EpisodeSave.Saved>((pinned as Outcome.Success).value)

        assertIs<ExclusionSave.Saved>((known.exclude("i1", 10, 11, "UTC") as Outcome.Success).value)
        assertIs<ExclusionSave.OverlapsEpisode>((known.exclude("i1", 21, 21, "UTC") as Outcome.Success).value)

        assertEquals(listOf(EpisodeSource.Manual), known.episodes.map { it.source })
    }

    @Test
    fun aFailureIsReturnedAndEmittedOnce() = runTest {
        flares.failure = AppError.Storage
        settings.failure = AppError.Storage
        insights.failure = AppError.Storage

        assertEquals(Outcome.Failure(AppError.Storage), flares.leaveMode("i1"))
        assertEquals(Outcome.Failure(AppError.Storage), settings.effective("i1", "UTC"))
        assertEquals(Outcome.Failure(AppError.Storage), insights.claim("p1", "a", "b", 1))
        assertEquals(1, flares.observeModes("p1").toList().size)
    }

    @Test
    fun settingsApplyTheDefaultsAndLimits() = runTest {
        assertEquals(7.0, (settings.effective("i1", "UTC") as Outcome.Success).value.threshold)
        settings.baselineMedian = 4.0
        assertEquals(6.0, (settings.effective("i1", "UTC") as Outcome.Success).value.threshold)

        settings.set("i1", FlareSettings(calmDays = 5), "UTC")

        assertEquals(5, (settings.effective("i1", "UTC") as Outcome.Success).value.calmDays)
        assertEquals(Outcome.Failure(AppError.Invalid), settings.set("i1", FlareSettings(threshold = 11.0), "UTC"))
    }

    @Test
    fun aFindingIsNewOnceAndOneIsNewADay() = runTest {
        assertEquals(Outcome.Success(InsightClaim.Claimed), insights.claim("p1", "lag", "dairy", 5))
        assertEquals(Outcome.Success(InsightClaim.AlreadySeen), insights.claim("p1", "lag", "dairy", 6))
        assertEquals(
            Outcome.Success(InsightClaim.DayTaken("lag", "dairy")),
            insights.claim("p1", "lag", "nuts", 5),
        )
        assertEquals(Outcome.Failure(AppError.Invalid), insights.claim("p1", "", "nuts", 7))
    }
}
