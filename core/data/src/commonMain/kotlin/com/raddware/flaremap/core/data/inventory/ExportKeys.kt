package com.raddware.flaremap.core.data.inventory

/** The column heads of the export's CSV files; `DataStrings.export` gives each its text. */
public enum class ExportColumn {
    Person,
    Relation,
    Hidden,
    Added,
    Illness,
    Archived,
    Metric,
    Type,
    Unit,
    Direction,
    Required,
    Retired,
    Date,
    Time,
    Item,
    Value,
    Meal,
    Portion,
    Tags,
    Drinks,
    EatingOut,
    Start,
    End,
    Minutes,
    Quality,
    Wakings,
    WokeBecauseOf,
    DayType,
    Treatment,
    DoseNote,
    Illnesses,
    AsNeeded,
    StartDate,
    StopDate,
    ScheduledTime,
    Status,
    MarkedAt,
    Reason,
}

/** The words in the cells of the export's CSV files that name no stored choice. */
public enum class ExportWord {
    Yes,
    No,
    Night,
    Nap,

    /** The note of a whole check-in. */
    CheckInNote,

    /** The travel flag of a check-in. */
    Travel,

    /** The stress flag of a check-in, apart from the Stress tracker's level. */
    StressFlag,
}
