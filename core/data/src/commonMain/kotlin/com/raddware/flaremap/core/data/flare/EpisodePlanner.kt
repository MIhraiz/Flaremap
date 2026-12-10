package com.raddware.flaremap.core.data.flare

import com.raddware.flaremap.core.analysis.baseline.BASELINE_AS_OF_DAYS_BEFORE_TODAY
import com.raddware.flaremap.core.analysis.baseline.BASELINE_MIN_DAYS_WITH_ENTRIES
import com.raddware.flaremap.core.analysis.baseline.Baseline
import com.raddware.flaremap.core.analysis.baseline.BaselinePolicy
import com.raddware.flaremap.core.analysis.baseline.BaselineSample
import com.raddware.flaremap.core.analysis.baseline.rollingBaseline
import com.raddware.flaremap.core.analysis.episode.DayRange
import com.raddware.flaremap.core.analysis.episode.DetectionPolicy
import com.raddware.flaremap.core.analysis.episode.EpisodeHistory
import com.raddware.flaremap.core.analysis.episode.PinnedEpisode
import com.raddware.flaremap.core.analysis.episode.SeverityReading
import com.raddware.flaremap.core.analysis.episode.detectEpisodes
import com.raddware.flaremap.core.analysis.episode.episodePeak
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckInRules
import kotlin.time.Instant

/** The width of a band entry: a band "7 to 8" is stored as 7 and reads as 7 to 8 (design review 11-b1). */
private const val BAND_WIDTH: Double = 1.0

/** The baseline as of the day before [todayDay], from [rows] (one value per entry, a band as its middle). */
internal fun baselineOf(rows: List<SeverityRow>, todayDay: Long): Outcome<Baseline> {
    val samples = rows.map { BaselineSample(it.day, (it.number + upper(it)) / 2) }
    return rollingBaseline(
        samples,
        todayDay - BASELINE_AS_OF_DAYS_BEFORE_TODAY,
        BaselinePolicy(BASELINE_MIN_DAYS_WITH_ENTRIES),
    )
}

internal fun medianOf(baseline: Baseline): Double? = (baseline as? Baseline.Established)?.median

internal fun daysOf(baseline: Baseline): Int = when (baseline) {
    is Baseline.Established -> baseline.daysWithEntries
    is Baseline.NotEnoughData -> baseline.daysWithEntries
}

/** What a detection run is for: whose illness, which day is today, and where new episode ids come from. */
internal class PlanRequest(val personId: String, val illnessId: String, val todayDay: Long, val nextId: () -> String)

/**
 * What detection writes for one illness: the episodes found in its entries with the threshold and calm days in force,
 * skipping excluded days and the episodes the person marked or edited, whose peaks are recomputed. A found episode
 * that starts on the day of one found before keeps its id, so a screen holding the id still finds it. `null` when
 * the stored readings cannot be analysed.
 */
internal fun planDetection(loaded: LoadedDetection, request: PlanRequest): DetectionWrite? {
    val baseline = (baselineOf(loaded.readings, request.todayDay) as? Outcome.Success)?.value
    val readings = loaded.readings.map {
        SeverityReading(Instant.fromEpochMilliseconds(it.time), it.day, it.number, upper(it))
    }
    val pinned = loaded.episodes.filter { it.isPinned() }
    val keptIds = loaded.episodes.filterNot { it.isPinned() }.associate { it.startDay to it.id }
    val policy = DetectionPolicy(
        FlareRules.effectiveThreshold(loaded.setting?.threshold, baseline?.let(::medianOf)),
        FlareRules.effectiveCalmDays(loaded.setting?.calmDays),
    )
    val history = EpisodeHistory(
        readings,
        loaded.exclusions.map { DayRange(it.fromDay, it.toDay) },
        pinned.map { PinnedEpisode(it.startDay, it.endDay) },
    )
    val found = (detectEpisodes(history, policy) as? Outcome.Success)?.value
    val peaks = pinned.map { (episodePeak(readings, it.startDay, it.endDay) as? Outcome.Success) }
    return if (baseline == null || found == null || peaks.any { it == null }) {
        null
    } else {
        DetectionWrite(
            detected = found.map { episode ->
                val peak = (episode.peak.low + episode.peak.high) / 2
                EpisodeEntity(
                    id = keptIds[episode.startDay] ?: request.nextId(),
                    personId = request.personId,
                    illnessId = request.illnessId,
                    startDay = episode.startDay,
                    endDay = episode.endDay,
                    peak = peak,
                    source = EpisodeSource.Detected.storedName,
                    startEdited = false,
                    endEdited = false,
                )
            },
            pinned = pinned.zip(peaks) { row, peak -> row.copy(peak = peak?.value?.let(::mid)) },
        )
    }
}

private fun upper(row: SeverityRow): Double =
    minOf(CheckInRules.MAX_SEVERITY.toDouble(), if (row.band) row.number + BAND_WIDTH else row.number)

private fun mid(reading: SeverityReading): Double = (reading.low + reading.high) / 2
