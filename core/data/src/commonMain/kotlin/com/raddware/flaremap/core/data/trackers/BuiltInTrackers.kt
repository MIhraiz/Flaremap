package com.raddware.flaremap.core.data.trackers

/**
 * The trackers that ship with the app, in the file format [TrackerParser] reads: the core set of SPEC B4. Cycle is opt
 * in and weather is filled in by another feature, both later (P2). The file carries keys only (L10N-06): a tracker is
 * added here with its entry in [TrackerKey] and its name in each language of `DataStrings`.
 */
internal object BuiltInTrackers {
    val JSON: String = """
    {
      "version": 1,
      "trackers": [
        { "key": "stress", "style": "shape_scale" },
        { "key": "exercise", "style": "duration", "unit": "minutes" },
        { "key": "caffeine", "style": "counter", "unit": "drinks" },
        { "key": "alcohol", "style": "counter", "unit": "drinks" },
        { "key": "water", "style": "counter", "unit": "glasses" }
      ]
    }
    """.trimIndent()
}
