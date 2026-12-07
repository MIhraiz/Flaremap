package com.raddware.flaremap.core.data.illnesses

/**
 * The illness templates that ship with the app, in the file format [TemplateParser] reads. Every list is a draft:
 * the owner reviews them in QA (P1 plan, Q8), and `docs/templates-draft.md` shows them in words. A template changes
 * only here, with no change to the code that reads it.
 */
internal object BuiltInTemplates {
    val JSON: String = """
    {
      "version": 1,
      "templates": [
        {
          "key": "eczema",
          "name": "Eczema",
          "draft": true,
          "metrics": [
            { "type": "scale", "name": "Itch", "required": true, "direction": "lower" },
            { "type": "body_area", "name": "Affected areas", "required": true, "direction": "none" },
            { "type": "scale", "name": "Skin soreness", "direction": "lower" },
            { "type": "yes_no", "name": "Sleep disturbed by itching", "direction": "none" },
            { "type": "photo", "name": "Skin photo", "direction": "none" },
            { "type": "note", "name": "Notes", "direction": "none" }
          ]
        },
        {
          "key": "ibs",
          "name": "IBS",
          "draft": true,
          "metrics": [
            { "type": "scale", "name": "Abdominal pain", "required": true, "direction": "lower" },
            { "type": "scale", "name": "Bloating", "direction": "lower" },
            { "type": "bristol", "name": "Stool type", "required": true, "direction": "none" },
            { "type": "count", "name": "Bowel movements", "direction": "lower", "unit": "movements" },
            { "type": "yes_no", "name": "Urgency", "direction": "none" },
            { "type": "note", "name": "Notes", "direction": "none" }
          ]
        },
        {
          "key": "migraine",
          "name": "Migraine",
          "draft": true,
          "metrics": [
            { "type": "scale", "name": "Headache intensity", "required": true, "direction": "lower" },
            { "type": "duration", "name": "Headache duration", "direction": "lower" },
            { "type": "yes_no", "name": "Nausea", "direction": "none" },
            { "type": "yes_no", "name": "Light or sound sensitivity", "direction": "none" },
            { "type": "yes_no", "name": "Aura", "direction": "none" },
            { "type": "note", "name": "Notes", "direction": "none" }
          ]
        },
        {
          "key": "asthma",
          "name": "Asthma",
          "draft": true,
          "metrics": [
            { "type": "scale", "name": "Breathlessness", "required": true, "direction": "lower" },
            { "type": "scale", "name": "Cough", "direction": "lower" },
            { "type": "yes_no", "name": "Night-time symptoms", "direction": "none" },
            { "type": "count", "name": "Rescue inhaler use", "required": true, "direction": "lower", "unit": "puffs" },
            { "type": "note", "name": "Notes", "direction": "none" }
          ]
        },
        {
          "key": "acne",
          "name": "Acne",
          "draft": true,
          "metrics": [
            { "type": "count", "name": "New breakouts", "direction": "lower", "unit": "spots" },
            { "type": "scale", "name": "Skin soreness", "direction": "lower" },
            { "type": "body_area", "name": "Affected areas", "required": true, "direction": "none" },
            { "type": "photo", "name": "Skin photo", "direction": "none" },
            { "type": "note", "name": "Notes", "direction": "none" }
          ]
        }
      ]
    }
    """.trimIndent()
}
