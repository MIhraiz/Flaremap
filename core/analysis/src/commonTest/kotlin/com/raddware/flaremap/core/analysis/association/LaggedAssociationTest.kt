package com.raddware.flaremap.core.analysis.association

import com.raddware.flaremap.core.analysis.baseline.BaselinePolicy
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * Tests of the lagged association engine (SPEC D2, P1 plan A3) over synthetic series. Every gate, cut-off and baseline
 * value here is a test value, not the product's: the product's are open (X6, Q14, Q15).
 */
class LaggedAssociationTest {
    private val baseline = BaselinePolicy(minDaysWithEntries = 7)
    private val policy = AssociationPolicy(minExposures = 5, minUnexposedDays = 5, baseline = baseline)

    /** For the hand-countable series: a baseline exists from the second day on. */
    private val handPolicy = policy.copy(baseline = BaselinePolicy(minDaysWithEntries = 1))

    private fun at(day: Long, hour: Int): Instant =
        Instant.fromEpochSeconds(day * SECONDS_PER_DAY + hour * SECONDS_PER_HOUR)

    private fun reading(day: Long, hour: Int, value: Double) =
        SeverityObservation(at = at(day, hour), epochDay = day, value = value)

    private fun success(outcome: Outcome<List<ExposureAssociation>>): List<ExposureAssociation> {
        val result = outcome as? Outcome.Success
        assertNotNull(result, "expected success but got $outcome")
        return result.value
    }

    private fun measured(association: ExposureAssociation, index: Int): WindowEvidence.Measured {
        val evidence = association.windows[index].evidence as? WindowEvidence.Measured
        assertNotNull(evidence, "window $index is not measured: ${association.windows[index].evidence}")
        return evidence
    }

    // ---- Windows, boundaries and gate: hand-countable series -------------------------------------------------

    /** Readings every 6 h on days 0 to 9, all 1.0, so the baseline is 1.0 and every adjusted value is 0. */
    private val flatReadings = (0L..9L).flatMap { day -> (0..18 step 6).map { reading(day, it, 1.0) } }

    private class CountCase(
        val name: String,
        val exposureAt: List<Instant>,
        val gates: Pair<Int, Int>,
        val expectedExposedReadings: List<Int?>,
        val expectedUnexposedDays: Int,
    )

    private val countCases = listOf(
        CountCase(
            name = "lag 0 and 6 h and 24 h fall in the window that starts there; 72 h is outside every window",
            exposureAt = listOf(at(3, 0)),
            gates = 1 to 1,
            expectedExposedReadings = listOf(1, 3, 8),
            expectedUnexposedDays = 6,
        ),
        CountCase(
            name = "an exposure after a reading never counts for it",
            exposureAt = listOf(at(9, 18)),
            gates = 1 to 1,
            expectedExposedReadings = listOf(1, null, null),
            expectedUnexposedDays = 9,
        ),
        CountCase(
            name = "one exposure followed by many readings is still one exposure, so a gate of 2 is not met",
            exposureAt = listOf(at(3, 0)),
            gates = 2 to 1,
            expectedExposedReadings = listOf(null, null, null),
            expectedUnexposedDays = 6,
        ),
        CountCase(
            name = "two exposures meet a gate of 2, and a reading reached by both is one reading",
            exposureAt = listOf(at(3, 0), at(3, 6)),
            gates = 2 to 1,
            expectedExposedReadings = listOf(2, 4, 9),
            expectedUnexposedDays = 6,
        ),
        CountCase(
            name = "many readings on few days do not meet the unexposed days gate",
            exposureAt = listOf(at(3, 0)),
            gates = 1 to 7,
            expectedExposedReadings = listOf(null, null, null),
            expectedUnexposedDays = 6,
        ),
    )

    @Test
    fun windowsBoundariesAndGateCountExposuresAndDays() {
        for (case in countCases) {
            val gated = handPolicy.copy(minExposures = case.gates.first, minUnexposedDays = case.gates.second)
            val result = success(
                laggedAssociations(listOf(ExposureSeries("x", case.exposureAt)), flatReadings, gated),
            ).single()
            case.expectedExposedReadings.forEachIndexed { index, exposed ->
                val evidence = result.windows[index].evidence
                if (exposed == null) {
                    assertTrue(evidence is WindowEvidence.BelowGate, "${case.name}: window $index, $evidence")
                } else {
                    assertTrue(evidence is WindowEvidence.Measured, "${case.name}: window $index, $evidence")
                    assertEquals(exposed, evidence.exposedReadings, "${case.name}: window $index exposed")
                    assertEquals(case.expectedUnexposedDays, evidence.unexposedDays, "${case.name}: unexposed days")
                }
            }
        }
    }

    @Test
    fun anExposureRepeatedAtTheSameInstantCountsOnce() {
        val gated = handPolicy.copy(minExposures = 2, minUnexposedDays = 1)
        val twice = ExposureSeries("x", listOf(at(3, 0), at(3, 0)))
        val result = success(laggedAssociations(listOf(twice), flatReadings, gated)).single()
        assertTrue(result.windows.all { it.evidence is WindowEvidence.BelowGate }, "one exposure logged twice")
    }

    @Test
    fun belowGateReportsTheProgress() {
        val gated = handPolicy.copy(minExposures = 2, minUnexposedDays = 7)
        val result = success(laggedAssociations(listOf(ExposureSeries("x", listOf(at(3, 0)))), flatReadings, gated))
        val evidence = result.single().windows[1].evidence
        assertEquals(
            WindowEvidence.BelowGate(exposures = 1, unexposedDays = 6, exposuresNeeded = 2, unexposedDaysNeeded = 7),
            evidence,
        )
    }

    @Test
    fun readingsWithoutABaselineAreLeftOutAndCounted() {
        val result = success(
            laggedAssociations(
                listOf(ExposureSeries("x", listOf(at(3, 0)))),
                flatReadings,
                handPolicy.copy(minExposures = 1, minUnexposedDays = 1),
            ),
        ).single()
        assertEquals(4, result.readingsWithoutBaseline, "day 0 has no earlier day to build a baseline from")
    }

    @Test
    fun noReadingsGivesProgressForEveryWindow() {
        val result =
            success(laggedAssociations(listOf(ExposureSeries("x", listOf(at(3, 0)))), emptyList(), handPolicy)).single()
        assertEquals(3, result.windows.size)
        assertTrue(result.windows.all { it.evidence is WindowEvidence.BelowGate })
    }

    @Test
    fun aKnownEffectGivesTheKnownDifference() {
        // Exposure on day 5 noon: the readings 8 h later (20:00, value 1.0) and 20 h later (day 6, 08:00, value 5.0)
        // are in the 6 to 24 h window, so their adjusted values 0 and 4 against the flat 1.0 baseline have mean 2.
        val readings = (0L..9L).flatMap { day ->
            listOf(8, 20).map { hour -> reading(day, hour, if (day == 6L && hour == 8) 5.0 else 1.0) }
        }
        val gated = handPolicy.copy(minExposures = 1, minUnexposedDays = 1)
        val result =
            success(laggedAssociations(listOf(ExposureSeries("x", listOf(at(5, 12)))), readings, gated)).single()
        val window = measured(result, 1)
        assertEquals(2, window.exposedReadings)
        assertEquals(2.0, window.meanDifference, 1e-9)
        // Exposed values 0 and 4 have variance 8 and the unexposed ones are all 0, so t = 2 / sqrt(8 / 2).
        val t = window.tStatistic
        assertNotNull(t)
        assertEquals(1.0, t, 1e-9)
    }

    /** Days 0 to 11, readings at 08:00 and 20:00, flat 1.0 except the [spikes] (day, hour) that read 5.0. */
    private fun spikedReadings(vararg spikes: Pair<Long, Int>) = (0L..11L).flatMap { day ->
        listOf(8, 20).map { hour -> reading(day, hour, if (day to hour in spikes) 5.0 else 1.0) }
    }

    private class WelchCase(
        val name: String,
        val exposureAt: Instant,
        val readings: List<SeverityObservation>,
        val expectedExposedReadings: Int,
        val tIsNull: Boolean,
    )

    private val welchCases = listOf(
        WelchCase(
            name = "an exposed group of one reading has no spread to measure",
            exposureAt = at(11, 12),
            readings = spikedReadings(),
            expectedExposedReadings = 1,
            tIsNull = true,
        ),
        WelchCase(
            name = "no spread in either group",
            exposureAt = at(5, 12),
            readings = spikedReadings(),
            expectedExposedReadings = 2,
            tIsNull = true,
        ),
        WelchCase(
            name = "spread only in the exposed group still gives a t",
            exposureAt = at(5, 12),
            readings = spikedReadings(6L to 8),
            expectedExposedReadings = 2,
            tIsNull = false,
        ),
        WelchCase(
            name = "spread only in the unexposed group still gives a t",
            exposureAt = at(5, 12),
            readings = spikedReadings(2L to 8),
            expectedExposedReadings = 2,
            tIsNull = false,
        ),
    )

    @Test
    fun theTStatisticIsNullOnlyWhenThereIsNothingToMeasure() {
        val gated = handPolicy.copy(minExposures = 1, minUnexposedDays = 1)
        for (case in welchCases) {
            val result = success(
                laggedAssociations(listOf(ExposureSeries("x", listOf(case.exposureAt))), case.readings, gated),
            ).single()
            val window = measured(result, 1)
            assertEquals(case.expectedExposedReadings, window.exposedReadings, case.name)
            assertEquals(case.tIsNull, window.tStatistic == null, "${case.name}: t was ${window.tStatistic}")
            window.tStatistic?.let { assertTrue(it.isFinite(), "${case.name}: t was $it") }
        }
    }

    @Test
    fun aSpikeInTheUnexposedGroupGivesANegativeT() {
        val gated = handPolicy.copy(minExposures = 1, minUnexposedDays = 1)
        val result = success(
            laggedAssociations(listOf(ExposureSeries("x", listOf(at(5, 12)))), spikedReadings(2L to 8), gated),
        ).single()
        val t = measured(result, 1).tStatistic
        assertNotNull(t)
        assertTrue(t < 0.0, "t was $t")
    }

    // ---- Invalid input ------------------------------------------------------------------------------------------

    private class InvalidCase(
        val name: String,
        val exposures: List<ExposureSeries>,
        val readings: List<SeverityObservation>,
        val policy: AssociationPolicy,
    )

    private val validExposures = listOf(ExposureSeries("x", listOf(at(3, 0))))

    private val invalidCases = listOf(
        InvalidCase("a gate under 1", validExposures, flatReadings, handPolicy.copy(minExposures = 0)),
        InvalidCase("an unexposed gate under 1", validExposures, flatReadings, policy.copy(minUnexposedDays = 0)),
        InvalidCase("no windows", validExposures, flatReadings, policy.copy(windows = emptyList())),
        InvalidCase(
            "an empty window",
            validExposures,
            flatReadings,
            policy.copy(windows = listOf(LagWindow(6.hours, 6.hours))),
        ),
        InvalidCase(
            "a window before zero",
            validExposures,
            flatReadings,
            policy.copy(windows = listOf(LagWindow((-1).hours, 6.hours))),
        ),
        InvalidCase(
            "an unusable baseline policy, with no readings",
            validExposures,
            emptyList(),
            policy.copy(baseline = BaselinePolicy(minDaysWithEntries = 0)),
        ),
        InvalidCase("a value that is not finite", validExposures, flatReadings + reading(5, 1, Double.NaN), policy),
        InvalidCase(
            "a repeated key",
            validExposures + ExposureSeries("x", emptyList()),
            flatReadings,
            policy,
        ),
    )

    @Test
    fun badInputFailsAsInvalid() {
        for (case in invalidCases) {
            assertEquals(
                Outcome.Failure(AppError.Invalid),
                laggedAssociations(case.exposures, case.readings, case.policy),
                case.name,
            )
        }
    }

    // ---- Baseline adjustment ------------------------------------------------------------------------------------

    @Test
    fun aSlowDriftIsNotMistakenForATrigger() {
        // Severity ramps up by 0.05 per day for 150 days; a food is eaten only on the last 40 days. Unadjusted, those
        // readings are far above the earlier unexposed ones. Adjusted for the baseline, they are not.
        val noise = Random(DRIFT_SEED)
        val readings = (0L until 150L).flatMap { day ->
            LOG_HOURS.map { hour -> reading(day, hour, 2.0 + 0.05 * day + noise.centredNoise()) }
        }
        val lateDays = (110L until 150L).map { at(it, 12) }
        val result = success(laggedAssociations(listOf(ExposureSeries("late", lateDays)), readings, policy)).single()
        val t = measured(result, 1).tStatistic
        assertNotNull(t)
        assertTrue(t < NOISE_T_CUT_OFF, "drift gave t = $t")
    }

    // ---- Planted trigger and noise, fixed seeds -------------------------------------------------------------------

    private class Synthetic(val exposures: List<ExposureSeries>, val readings: List<SeverityObservation>)

    /**
     * 150 days, three readings a day. "dairy" is eaten at noon on about 15% of days and adds [TRIGGER_EFFECT] to every
     * reading 6 to 24 h later; "gluten" and "nuts" are eaten as often and change nothing.
     */
    private fun synthetic(seed: Int, withTrigger: Boolean): Synthetic {
        val random = Random(seed)
        fun eatingDays() = (0L until DAYS).filter { random.nextDouble() < EATING_RATE }
        val dairy = eatingDays()
        val gluten = eatingDays()
        val nuts = eatingDays()
        val readings = (0L until DAYS).flatMap { day ->
            LOG_HOURS.map { hour ->
                val sinceDairy = dairy.map { (day - it) * 24 + hour - 12 }.filter { it >= 0 }
                val planted = withTrigger && sinceDairy.any { it >= 6 && it < 24 }
                reading(day, hour, 3.0 + random.centredNoise() + if (planted) TRIGGER_EFFECT else 0.0)
            }
        }
        return Synthetic(
            exposures = listOf("dairy" to dairy, "gluten" to gluten, "nuts" to nuts)
                .map { (key, days) -> ExposureSeries(key, days.map { at(it, 12) }) },
            readings = readings,
        )
    }

    private fun associations(data: Synthetic) = success(laggedAssociations(data.exposures, data.readings, policy))
        .associateBy { it.key }

    private fun tStatistics(association: ExposureAssociation): List<Double> = association.windows.indices.map { index ->
        val t = measured(association, index).tStatistic
        assertNotNull(t, "${association.key}, window $index: no spread in noisy data means a wrong null")
        t
    }

    @Test
    fun aPlantedTriggerIsRecoveredOverManySeeds() {
        for (seed in SEEDS) {
            val dairy = tStatistics(associations(synthetic(seed, withTrigger = true)).getValue("dairy"))
            assertTrue(dairy[1] >= TRIGGER_T_CUT_OFF, "seed $seed: t in the 6 to 24 h window was ${dairy[1]}")
            assertEquals(dairy.max(), dairy[1], "seed $seed: the planted window is not the strongest: $dairy")
        }
    }

    @Test
    fun noiseIsNotRecoveredAsATriggerOverManySeeds() {
        for (seed in SEEDS) {
            val found = associations(synthetic(seed, withTrigger = true))
            for (key in listOf("gluten", "nuts")) {
                val t = tStatistics(found.getValue(key))
                assertTrue(t.all { it < NOISE_T_CUT_OFF }, "seed $seed: $key gave $t")
            }
            val pure = associations(synthetic(seed, withTrigger = false))
            for ((key, association) in pure) {
                val t = tStatistics(association)
                assertTrue(t.all { it < NOISE_T_CUT_OFF }, "seed $seed, no trigger: $key gave $t")
            }
        }
    }

    private fun Random.centredNoise(): Double = (nextDouble() + nextDouble() + nextDouble() - 1.5) * NOISE_SCALE

    private companion object {
        const val SECONDS_PER_DAY = 86_400L
        const val SECONDS_PER_HOUR = 3_600L
        const val DAYS = 150L
        const val EATING_RATE = 0.15
        const val TRIGGER_EFFECT = 2.0
        const val NOISE_SCALE = 2.0
        const val DRIFT_SEED = 7
        val LOG_HOURS = listOf(8, 14, 20)
        val SEEDS = (1..60).toList()

        /**
         * Test cut-offs on t; not product values. Over these seeds the planted window's t ran from 7.6 to 16.6 and
         * noise's from -3.9 to 3.8, so one cut-off between them separates the two.
         */
        const val TRIGGER_T_CUT_OFF = 5.5
        const val NOISE_T_CUT_OFF = 5.5
    }
}
