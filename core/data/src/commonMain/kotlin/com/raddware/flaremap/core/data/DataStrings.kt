package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.data.illnesses.MetricKey
import com.raddware.flaremap.core.data.illnesses.TemplateKey
import com.raddware.flaremap.core.data.meals.StarterTagKey
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/**
 * The texts of `core:data`: the names of the built-in data, looked up by key (ADR 0012, L10N-02, L10N-06). Each
 * language answers every key with a `when` that has no `else`, so a key without a text does not compile.
 */
public interface DataStrings {
    /** The illness templates and their metrics. */
    public val templates: Templates

    /** The starter food tags. */
    public val tags: Tags

    /** The trackers. */
    public val trackers: Trackers

    /** The units of the templates' counts and of the trackers. */
    public val units: Units

    /** The part for the illness templates. */
    public interface Templates {
        /** A template's name, which becomes the illness name when one is made from it. */
        public fun template(key: TemplateKey): String

        /** A metric's name, copied into the illness made from its template. */
        public fun metric(key: MetricKey): String
    }

    /** The part for the starter food tags. */
    public interface Tags {
        /** The name a starter tag shows until someone renames it. */
        public fun tag(key: StarterTagKey): String
    }

    /** The part for the trackers. */
    public interface Trackers {
        /** A tracker's name. */
        public fun tracker(key: TrackerKey): String
    }

    /** The part for the units. */
    public interface Units {
        /** [count] with its unit, as the whole text ("3 puffs"), so no caller joins a number to a unit (L10N-04). */
        public fun amount(key: UnitKey, count: Int): String

        /** The unit on its own, as a name for several ("puffs"); this is what a metric made from a template keeps. */
        public fun name(key: UnitKey): String
    }
}

/** This module's texts in [language]. */
public fun dataStrings(language: AppLanguage): DataStrings =
    language.pick(english = EnglishDataStrings, arabic = ArabicDataStrings)
