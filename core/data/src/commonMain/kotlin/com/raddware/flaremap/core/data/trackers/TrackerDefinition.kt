package com.raddware.flaremap.core.data.trackers

import com.raddware.flaremap.core.common.Outcome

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
 * One tracker, as the definition file gives it. [key] is stored with every switch and entry. It has no display name:
 * the name, like every string, comes from the string tables with the localization ADR, looked up by [key]. [unit] is
 * a key too (`minutes`, `drinks`), set for a [InputStyle.Counter] or [InputStyle.Duration] and `null` otherwise.
 */
public data class TrackerDefinition(val key: String, val style: InputStyle, val unit: String?)

/** The trackers the app offers. A tracker added to the definition file appears here with no code change. */
public interface TrackerDefinitionRepository {
    /** The definitions in the order they are offered. `AppError.Unexpected` if the shipped file cannot be read. */
    public suspend fun definitions(): Outcome<List<TrackerDefinition>>
}
