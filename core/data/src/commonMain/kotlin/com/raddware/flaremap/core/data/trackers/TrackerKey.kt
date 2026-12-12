package com.raddware.flaremap.core.data.trackers

/**
 * The built-in trackers (L10N-06). [storedName] is the tracker's key in the definition file and the key stored with
 * every switch and entry, which is why callers of `TrackerRepository` read it; it never changes.
 */
public enum class TrackerKey(public val storedName: String) {
    Stress("stress"),
    Exercise("exercise"),
    Caffeine("caffeine"),
    Alcohol("alcohol"),
    Water("water"),
}
