package com.raddware.flaremap.core.data.illnesses

/**
 * The illness templates that ship with the app, in the file format [TemplateParser] reads. The file carries keys only
 * (L10N-06): the template, metric and unit names are in `DataStrings`. Every list is a draft: the owner reviews them in
 * QA (P1 plan, Q8), and `docs/templates-draft.md` shows them in words. A template or metric with a new key needs its
 * entry in [TemplateKey] or [MetricKey] and its text in each language; a list that only reorders or reuses keys changes
 * only here.
 */
internal object BuiltInTemplates {
    val JSON: String = """
    {
      "version": 1,
      "templates": [
        {
          "key": "eczema",
          "draft": true,
          "metrics": [
            { "key": "itch", "type": "scale", "required": true, "direction": "lower" },
            { "key": "affected_areas", "type": "body_area", "required": true, "direction": "none" },
            { "key": "skin_soreness", "type": "scale", "direction": "lower" },
            { "key": "sleep_disturbed_by_itching", "type": "yes_no", "direction": "none" },
            { "key": "skin_photo", "type": "photo", "direction": "none" },
            { "key": "notes", "type": "note", "direction": "none" }
          ]
        },
        {
          "key": "ibs",
          "draft": true,
          "metrics": [
            { "key": "abdominal_pain", "type": "scale", "required": true, "direction": "lower" },
            { "key": "bloating", "type": "scale", "direction": "lower" },
            { "key": "stool_type", "type": "bristol", "required": true, "direction": "none" },
            { "key": "bowel_movements", "type": "count", "direction": "lower", "unit": "movements" },
            { "key": "urgency", "type": "yes_no", "direction": "none" },
            { "key": "notes", "type": "note", "direction": "none" }
          ]
        },
        {
          "key": "migraine",
          "draft": true,
          "metrics": [
            { "key": "headache_intensity", "type": "scale", "required": true, "direction": "lower" },
            { "key": "headache_duration", "type": "duration", "direction": "lower" },
            { "key": "nausea", "type": "yes_no", "direction": "none" },
            { "key": "light_or_sound_sensitivity", "type": "yes_no", "direction": "none" },
            { "key": "aura", "type": "yes_no", "direction": "none" },
            { "key": "notes", "type": "note", "direction": "none" }
          ]
        },
        {
          "key": "asthma",
          "draft": true,
          "metrics": [
            { "key": "breathlessness", "type": "scale", "required": true, "direction": "lower" },
            { "key": "cough", "type": "scale", "direction": "lower" },
            { "key": "night_time_symptoms", "type": "yes_no", "direction": "none" },
            { "key": "rescue_inhaler_use", "type": "count", "required": true, "direction": "lower", "unit": "puffs" },
            { "key": "notes", "type": "note", "direction": "none" }
          ]
        },
        {
          "key": "acne",
          "draft": true,
          "metrics": [
            { "key": "new_breakouts", "type": "count", "direction": "lower", "unit": "spots" },
            { "key": "skin_soreness", "type": "scale", "direction": "lower" },
            { "key": "affected_areas", "type": "body_area", "required": true, "direction": "none" },
            { "key": "skin_photo", "type": "photo", "direction": "none" },
            { "key": "notes", "type": "note", "direction": "none" }
          ]
        }
      ]
    }
    """.trimIndent()
}
