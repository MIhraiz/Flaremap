package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.data.checkin.BodyRegion
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricKey
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.illnesses.TemplateKey
import com.raddware.flaremap.core.data.inventory.ExportColumn
import com.raddware.flaremap.core.data.inventory.ExportWord
import com.raddware.flaremap.core.data.meals.Portion
import com.raddware.flaremap.core.data.meals.StarterTagKey
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.sleep.DayKind
import com.raddware.flaremap.core.data.sleep.SleepTag
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.data.treatments.DoseStatus
import com.raddware.flaremap.core.data.treatments.TreatmentKind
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

    /** The heads and words of the export's CSV files. */
    public val export: Export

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

    /** The part for the export's CSV files. */
    public interface Export {
        /** The choices a record stores by key. */
        public val kinds: ExportKinds

        /** The head of a column. */
        public fun column(key: ExportColumn): String

        /** A word in a cell. */
        public fun word(key: ExportWord): String

        /** A region of the body map. */
        public fun region(key: BodyRegion): String

        /** A region's name with its severity, as one text ("Face 5"). */
        public fun regionSeverity(region: String, severity: Int): String

        /** A tracker's name with its amount, in [unit] when it has one, as one text ("Water: 2 glasses"). */
        public fun trackerAmount(tracker: String, unit: UnitKey?, count: Int): String

        /**
         * [items] in one cell. A single one is kept as it is; of several, each is isolated, since some are typed names
         * and a list of Arabic and English names would otherwise be shown out of order.
         */
        public fun list(items: List<String>): String
    }

    /** The part for the choices in the export's CSV files. */
    public interface ExportKinds {
        public fun relation(key: Relation): String

        public fun metricType(key: MetricType): String

        /** Which way is better; `null` for a metric that has no direction. */
        public fun direction(key: MetricDirection): String?

        public fun portion(key: Portion): String

        public fun sleepTag(key: SleepTag): String

        public fun dayKind(key: DayKind): String

        public fun treatmentKind(key: TreatmentKind): String

        public fun doseStatus(key: DoseStatus): String
    }
}

/** This module's texts in [language]. */
public fun dataStrings(language: AppLanguage): DataStrings =
    language.pick(english = EnglishDataStrings, arabic = ArabicDataStrings)
