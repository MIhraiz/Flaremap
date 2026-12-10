package com.raddware.flaremap.core.data.flare

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.sleep.TODAY
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FlareSettingsAndInsightsTest {
    @Test
    fun `without a baseline the threshold is 7 and calm days 3`() = withFlare { f ->
        f.log(TODAY - 1, 4.0)

        val effective = f.settings.effective(f.illnessId, "UTC").value()

        assertEquals(EffectiveFlareSettings(7.0, 3, baselineMedian = null, baselineDays = 1), effective)
    }

    @Test
    fun `with seven days of entries the threshold is the baseline plus 2`() = withFlare { f ->
        (TODAY - 7 until TODAY).forEach { f.log(it, 4.0) }

        val effective = f.settings.effective(f.illnessId, "UTC").value()

        assertEquals(EffectiveFlareSettings(6.0, 3, baselineMedian = 4.0, baselineDays = 7), effective)
    }

    @Test
    fun `today's entry is left out of the baseline`() = withFlare { f ->
        listOf(2.0, 2.0, 2.0, 6.0, 6.0, 6.0, 6.0).forEachIndexed { i, level -> f.log(TODAY - 7 + i, level) }
        f.log(TODAY, 2.0)

        assertEquals(6.0, f.settings.effective(f.illnessId, "UTC").value().baselineMedian)
    }

    @Test
    fun `entries older than 28 days are left out of the baseline`() = withFlare { f ->
        (TODAY - 29 until TODAY - 22).forEach { f.log(it, 4.0) }

        assertNull(f.settings.effective(f.illnessId, "UTC").value().baselineMedian)
    }

    @Test
    fun `the default threshold is capped at 10`() = withFlare { f ->
        (TODAY - 7 until TODAY).forEach { f.log(it, 9.0) }

        assertEquals(10.0, f.settings.effective(f.illnessId, "UTC").value().threshold)
    }

    @Test
    fun `a threshold the person set replaces the default and detection uses it`() = withFlare { f ->
        f.log(90, 8.0)
        assertEquals(1, f.episodes().size)

        f.settings.set(f.illnessId, FlareSettings(threshold = 9.0), "UTC").value()

        assertEquals(9.0, f.settings.effective(f.illnessId, "UTC").value().threshold)
        assertTrue(f.episodes().isEmpty())
        assertEquals(FlareSettings(threshold = 9.0), f.settings.observe(f.illnessId).first().value())
    }

    @Test
    fun `calm days the person set end a flare sooner`() = withFlare { f ->
        f.settings.set(f.illnessId, FlareSettings(calmDays = 1), "UTC").value()
        f.log(90, 8.0)

        f.log(91, 2.0)

        assertEquals(90L, f.episodes().single().endDay)
    }

    @Test
    fun `values out of range and unknown illnesses are refused`() = withFlare { f ->
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            f.settings.set(f.illnessId, FlareSettings(threshold = 11.0), "UTC"),
        )
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            f.settings.set(f.illnessId, FlareSettings(calmDays = 15), "UTC"),
        )
        assertEquals(Outcome.Failure(AppError.NotFound), f.settings.set("none", FlareSettings(), "UTC"))
        assertEquals(Outcome.Failure(AppError.NotFound), f.settings.effective("none", "UTC"))
        assertEquals(0, f.database.count("flare_setting"))
    }

    @Test
    fun `a finding is new once and one is new a day`() = withFlare { f ->
        val person = f.people.sam.id

        assertEquals(InsightClaim.Claimed, f.insights.claim(person, "lag", "dairy", TODAY).value())
        assertEquals(InsightClaim.AlreadySeen, f.insights.claim(person, "lag", "dairy", TODAY + 1).value())
        assertEquals(InsightClaim.DayTaken("lag", "dairy"), f.insights.claim(person, "lag", "nuts", TODAY).value())
        assertEquals(InsightClaim.Claimed, f.insights.claim(person, "lag", "nuts", TODAY + 1).value())
        assertEquals(2, f.database.count("insight_seen"))
    }

    @Test
    fun `what one person saw is new to another`() = withFlare { f ->
        f.insights.claim(f.people.sam.id, "lag", "dairy", TODAY).value()

        assertEquals(InsightClaim.Claimed, f.insights.claim(f.people.alex.id, "lag", "dairy", TODAY).value())
    }

    @Test
    fun `bad keys and unknown people are refused`() = withFlare { f ->
        val person = f.people.sam.id
        assertEquals(Outcome.Failure(AppError.Invalid), f.insights.claim(person, "", "dairy", TODAY))
        assertEquals(Outcome.Failure(AppError.Invalid), f.insights.claim(person, "lag", " dairy", TODAY))
        assertEquals(Outcome.Failure(AppError.NotFound), f.insights.claim("none", "lag", "dairy", TODAY))
        assertEquals(0, f.database.count("insight_seen"))
    }
}
