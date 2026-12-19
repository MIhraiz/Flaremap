package com.raddware.flaremap.core.data.inventory

/**
 * Every table of the database, with a table after the ones it points at, so the export can be read back in its own
 * order. A table added to the database is added here: `DataExportTest` compares the two.
 */
internal enum class ExportTable(val storedName: String) {
    Setting("setting"),
    Person("person"),
    PersonSetting("person_setting"),
    TrackerSwitch("tracker_switch"),
    Illness("illness"),
    Metric("metric"),
    CheckIn("check_in"),
    IllnessEntry("illness_entry"),
    MetricValue("metric_value"),
    RegionValue("region_value"),
    FoodTag("food_tag"),
    UsualMeal("usual_meal"),
    UsualMealTag("usual_meal_tag"),
    Meal("meal"),
    MealTag("meal_tag"),
    TrackerEntry("tracker_entry"),
    Night("night"),
    NightTag("night_tag"),
    Nap("nap"),
    Treatment("treatment"),
    TreatmentTime("treatment_time"),
    TreatmentIllness("treatment_illness"),
    Dose("dose"),
    FlareSetting("flare_setting"),
    FlareMode("flare_mode"),
    Episode("episode"),
    EpisodeExclusion("episode_exclusion"),
    InsightSeen("insight_seen"),
}
