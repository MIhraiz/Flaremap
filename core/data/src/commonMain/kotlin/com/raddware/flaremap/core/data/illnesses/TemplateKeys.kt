package com.raddware.flaremap.core.data.illnesses

/** The built-in illness templates (L10N-06). [storedName] is the template's key in the file and on an illness. */
public enum class TemplateKey(internal val storedName: String) {
    Eczema("eczema"),
    Ibs("ibs"),
    Migraine("migraine"),
    Asthma("asthma"),
    Acne("acne"),
}

/** The metrics of the built-in templates (L10N-06). [storedName] is the metric's key in the template file. */
public enum class MetricKey(internal val storedName: String) {
    Itch("itch"),
    AffectedAreas("affected_areas"),
    SkinSoreness("skin_soreness"),
    SleepDisturbedByItching("sleep_disturbed_by_itching"),
    SkinPhoto("skin_photo"),
    Notes("notes"),
    AbdominalPain("abdominal_pain"),
    Bloating("bloating"),
    StoolType("stool_type"),
    BowelMovements("bowel_movements"),
    Urgency("urgency"),
    HeadacheIntensity("headache_intensity"),
    HeadacheDuration("headache_duration"),
    Nausea("nausea"),
    LightOrSoundSensitivity("light_or_sound_sensitivity"),
    Aura("aura"),
    Breathlessness("breathlessness"),
    Cough("cough"),
    NightTimeSymptoms("night_time_symptoms"),
    RescueInhalerUse("rescue_inhaler_use"),
    NewBreakouts("new_breakouts"),
}

/** The entry of [TemplateKey] whose stored name is [storedName], or `null` for one the app does not know. */
internal fun templateKeyOrNull(storedName: String): TemplateKey? =
    TemplateKey.entries.firstOrNull { it.storedName == storedName }

/** The entry of [MetricKey] whose stored name is [storedName], or `null` for one the app does not know. */
internal fun metricKeyOrNull(storedName: String): MetricKey? =
    MetricKey.entries.firstOrNull { it.storedName == storedName }
