package com.raddware.flaremap.core.data.trackers

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.UnitKey

/**
 * How a tracker is filled in (SPEC B4). The style also fixes what the amount of an entry means, so a tracker has no
 * separate type: see [TrackerRules.isValidAmount]. [storedName] is the key used in the definition file.
 */
public enum class InputStyle(internal val storedName: String) {
    /** A neutral level, 1 to 5 (the Stress tracker). */
    ShapeScale("shape_scale"),

    /** A count, added one tap at a time (caffeine, alcohol, water). */
    Counter("counter"),

    /** A length of time in whole minutes, chosen from chips (exercise). */
    Duration("duration"),

    /** On or off (cycle, once it ships). */
    Toggle("toggle"),
}

/**
 * One tracker, as the definition file gives it. [key] is stored with every switch and entry, as its
 * [TrackerKey.storedName]. It has no name of its own: `DataStrings.trackers` gives the name in each language, and
 * `DataStrings.units` the [unit] (L10N-06), which is set for a [InputStyle.Counter] or [InputStyle.Duration] and
 * `null` otherwise.
 */
public data class TrackerDefinition(val key: TrackerKey, val style: InputStyle, val unit: UnitKey?)

/**
 * The trackers the app offers. A tracker added to the definition file appears here once its key has an entry in
 * [TrackerKey] and a name in each language.
 */
public interface TrackerDefinitionRepository {
    /** The definitions in the order they are offered. `AppError.Unexpected` if the shipped file cannot be read. */
    public suspend fun definitions(): Outcome<List<TrackerDefinition>>
}
