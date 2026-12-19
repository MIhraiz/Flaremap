package com.raddware.flaremap.core.data.flare

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.illnesses.persons
import com.raddware.flaremap.core.data.illnesses.saved
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.sleep.TODAY
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoomFlareRepositoryTest {
    @Test
    fun `a flare above the threshold starts an episode after a write`() = withFlare { f ->
        f.log(90, 8.0)
        f.log(91, 9.0)

        val episode = f.episodes().single()
        assertEquals(90L, episode.startDay)
        assertNull(episode.endDay)
        assertEquals(9.0, episode.peak)
        assertEquals(EpisodeSource.Detected, episode.source)
    }

    @Test
    fun `a detected episode keeps its id while it starts on the same day`() = withFlare { f ->
        f.log(90, 8.0)
        val first = f.episodes().single()

        f.log(91, 9.0)

        assertEquals(first.id, f.episodes().single().id)
    }

    @Test
    fun `an entry at the threshold is no flare`() = withFlare { f ->
        f.log(90, 7.0)

        assertTrue(f.episodes().isEmpty())
    }

    @Test
    fun `a band entry counts as its middle`() = withFlare { f ->
        f.log(90, 7.0, band = true)

        assertEquals(7.5, f.episodes().single().peak)
    }

    @Test
    fun `three calm days in a row end a flare on its last flare day`() = withFlare { f ->
        f.log(90, 8.0)
        f.log(91, 9.0)
        f.log(92, 2.0)
        f.log(93, 2.0)
        assertNull(f.episodes().single().endDay)

        f.log(94, 2.0)

        assertEquals(91L, f.episodes().single().endDay)
    }

    @Test
    fun `editing a sheet down removes the episode it made`() = withFlare { f ->
        val sheet = f.log(90, 8.0)
        assertEquals(1, f.episodes().size)

        f.checkIns.update(sheet.id, f.sheet(90, 3.0)).value()

        assertTrue(f.episodes().isEmpty())
    }

    @Test
    fun `deleting a sheet removes the episode it made`() = withFlare { f ->
        val sheet = f.log(90, 8.0)

        f.checkIns.delete(sheet.id).value()

        assertTrue(f.episodes().isEmpty())
    }

    @Test
    fun `detection replaces the episodes it found before instead of adding to them`() = withFlare { f ->
        f.log(90, 8.0)
        f.log(91, 8.0)
        f.log(92, 8.0)

        assertEquals(1, f.episodes().size)
        assertEquals(1, f.database.count("episode"))
    }

    @Test
    fun `an episode the person marked survives detection and gets a peak`() = withFlare { f ->
        f.log(80, 4.0)
        val marked = f.flares.markEpisode(f.illnessId, 79, 82, "UTC").value()
        assertIs<EpisodeSave.Saved>(marked)

        f.log(90, 9.0)

        val episodes = f.episodes()
        assertEquals(2, episodes.size)
        val manual = episodes.single { it.source == EpisodeSource.Manual }
        assertEquals(79L, manual.startDay)
        assertEquals(82L, manual.endDay)
        assertEquals(4.0, manual.peak)
    }

    @Test
    fun `an edited edge wins over the next detection`() = withFlare { f ->
        f.log(90, 8.0)
        val detected = f.episodes().single()

        val saved = f.flares.editEpisode(detected.id, 88, null, "UTC").value()
        assertIs<EpisodeSave.Saved>(saved)
        f.log(91, 9.0)

        val episode = f.episodes().single()
        assertEquals(88L, episode.startDay)
        assertTrue(episode.startEdited)
        assertEquals(false, episode.endEdited)
        assertEquals(9.0, episode.peak)
    }

    @Test
    fun `an edited end wins over the next detection`() = withFlare { f ->
        f.log(90, 8.0)
        val detected = f.episodes().single()

        f.flares.editEpisode(detected.id, 90, 95, "UTC").value()
        f.log(91, 9.0)

        val episode = f.episodes().single()
        assertEquals(95L, episode.endDay)
        assertTrue(episode.endEdited)
        assertEquals(false, episode.startEdited)
    }

    @Test
    fun `an edit that moves no edge marks none`() = withFlare { f ->
        f.log(90, 8.0)
        val detected = f.episodes().single()

        f.flares.editEpisode(detected.id, 90, null, "UTC").value()

        assertEquals(false, f.episodes().single().isPinned)
    }

    @Test
    fun `an episode that runs into another one the person marked is refused`() = withFlare { f ->
        f.flares.markEpisode(f.illnessId, 70, 75, "UTC").value()

        val result = f.flares.markEpisode(f.illnessId, 75, 80, "UTC").value()

        assertIs<EpisodeSave.OverlapsEpisode>(result)
        assertEquals(1, f.database.count("episode"))
    }

    @Test
    fun `an episode over days marked not a flare is refused`() = withFlare { f ->
        f.flares.exclude(f.illnessId, 70, 72, "UTC").value()

        val result = f.flares.markEpisode(f.illnessId, 71, 74, "UTC").value()

        assertIs<EpisodeSave.InExcludedDays>(result)
    }

    @Test
    fun `days marked not a flare drop a detected episode on them and later entries stay out`() = withFlare { f ->
        f.log(90, 8.0)
        f.log(91, 8.0)
        assertEquals(1, f.episodes().size)

        f.flares.exclude(f.illnessId, 90, 92, "UTC").value()
        assertTrue(f.episodes().isEmpty())
        f.log(92, 9.0)

        assertTrue(f.episodes().isEmpty())
    }

    @Test
    fun `taking the days back lets detection find the episode again`() = withFlare { f ->
        f.log(90, 8.0)
        val exclusion = (f.flares.exclude(f.illnessId, 90, 90, "UTC").value() as ExclusionSave.Saved).exclusion
        assertTrue(f.episodes().isEmpty())

        f.flares.removeExclusion(exclusion.id, "UTC").value()

        assertEquals(1, f.episodes().size)
    }

    @Test
    fun `days cannot be marked over an episode the person marked`() = withFlare { f ->
        f.flares.markEpisode(f.illnessId, 70, 75, "UTC").value()

        val result = f.flares.exclude(f.illnessId, 74, 76, "UTC").value()

        assertIs<ExclusionSave.OverlapsEpisode>(result)
        assertEquals(0, f.database.count("episode_exclusion"))
    }

    @Test
    fun `only an episode the person marked can be deleted`() = withFlare { f ->
        f.log(90, 8.0)
        val detected = f.episodes().single()
        val marked = (f.flares.markEpisode(f.illnessId, 70, 75, "UTC").value() as EpisodeSave.Saved).episode

        assertEquals(Outcome.Failure(AppError.Invalid), f.flares.deleteEpisode(detected.id, "UTC"))
        assertEquals(Outcome.Success(Unit), f.flares.deleteEpisode(marked.id, "UTC"))
        assertEquals(1, f.episodes().size)
    }

    @Test
    fun `days out of order and unknown ids are refused`() = withFlare { f ->
        assertEquals(Outcome.Failure(AppError.Invalid), f.flares.markEpisode(f.illnessId, 5, 4, "UTC"))
        assertEquals(Outcome.Failure(AppError.Invalid), f.flares.exclude(f.illnessId, 5, 4, "UTC"))
        assertEquals(Outcome.Failure(AppError.NotFound), f.flares.markEpisode("none", 4, 5, "UTC"))
        assertEquals(Outcome.Failure(AppError.NotFound), f.flares.editEpisode("none", 4, 5, "UTC"))
        assertEquals(Outcome.Failure(AppError.NotFound), f.flares.deleteEpisode("none", "UTC"))
        assertEquals(Outcome.Failure(AppError.NotFound), f.flares.exclude("none", 4, 5, "UTC"))
        assertEquals(Outcome.Failure(AppError.NotFound), f.flares.removeExclusion("none", "UTC"))
    }

    @Test
    fun `a zone that does not exist is invalid`() = withFlare { f ->
        assertEquals(Outcome.Failure(AppError.Invalid), f.flares.markEpisode(f.illnessId, 4, 5, "Nowhere/Land"))
    }

    @Test
    fun `leaving flare mode does not end an episode`() = withFlare { f ->
        f.log(90, 8.0)
        f.flares.enterMode(f.illnessId, ModeSource.Suggested).value()

        f.flares.leaveMode(f.illnessId).value()

        assertNull(f.episodes().single().endDay)
        assertTrue(f.flares.observeModes(f.people.sam.id).first().value().isEmpty())
    }

    @Test
    fun `entering flare mode twice keeps the first time and source`() = withFlare { f ->
        val first = f.flares.enterMode(f.illnessId, ModeSource.Suggested).value()
        f.people.clock.now = f.people.clock.now + kotlin.time.Duration.parse("1h")

        val again = f.flares.enterMode(f.illnessId, ModeSource.Manual).value()

        assertEquals(first, again)
        assertEquals(1, f.database.count("flare_mode"))
    }

    @Test
    fun `flare mode of an unknown illness is not found`() = withFlare { f ->
        assertEquals(Outcome.Failure(AppError.NotFound), f.flares.enterMode("none", ModeSource.Manual))
        assertEquals(Outcome.Failure(AppError.NotFound), f.flares.leaveMode("none"))
    }

    @Test
    fun `flare rows carry the person of their illness and go with the person`() = withFlare { f ->
        f.log(90, 8.0)
        f.flares.enterMode(f.illnessId, ModeSource.Manual).value()
        f.flares.exclude(f.illnessId, 10, 11, "UTC").value()
        f.settings.set(f.illnessId, FlareSettings(threshold = 5.0), "UTC").value()
        f.insights.claim(f.people.sam.id, "rule", "finding", TODAY).value()
        val samId = f.people.sam.id
        listOf("episode", "flare_mode", "episode_exclusion", "flare_setting", "insight_seen").forEach { table ->
            assertEquals(listOf(samId), f.database.persons(table), table)
        }

        f.people.people.delete(samId).value()

        listOf("episode", "flare_mode", "episode_exclusion", "flare_setting", "insight_seen").forEach { table ->
            assertEquals(0, f.database.count(table), table)
        }
    }

    @Test
    fun `another person's illness is never touched by detection`() = withFlare { f ->
        val alexIllness = f.people.illnesses.create(
            f.people.alex.id,
            com.raddware.flaremap.core.data.illnesses.ECZEMA,
            listOf(com.raddware.flaremap.core.data.illnesses.ITCH),
        ).saved()
        f.log(90, 9.0)

        assertEquals(1, f.database.count("episode"))
        assertEquals(
            emptyList(),
            f.flares.observeEpisodes(f.people.alex.id, alexIllness.id).first().value(),
        )
    }
}
