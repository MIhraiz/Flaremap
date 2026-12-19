package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.data.illnesses.MetricKey
import com.raddware.flaremap.core.data.illnesses.TemplateKey
import com.raddware.flaremap.core.data.meals.StarterTagKey
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.localization.pluralEnglish

/** [DataStrings] in English. Every list is a draft the owner reviews in QA (P1 plan, Q8). */
internal object EnglishDataStrings : DataStrings {
    override val templates: DataStrings.Templates = EnglishTemplates
    override val tags: DataStrings.Tags = EnglishTags
    override val trackers: DataStrings.Trackers = EnglishTrackers
    override val units: DataStrings.Units = EnglishUnits
    override val export: DataStrings.Export = EnglishExportStrings
}

private object EnglishTemplates : DataStrings.Templates {
    override fun template(key: TemplateKey): String = when (key) {
        TemplateKey.Eczema -> "Eczema"
        TemplateKey.Ibs -> "IBS"
        TemplateKey.Migraine -> "Migraine"
        TemplateKey.Asthma -> "Asthma"
        TemplateKey.Acne -> "Acne"
    }

    override fun metric(key: MetricKey): String = when (key) {
        MetricKey.Itch -> "Itch"
        MetricKey.AffectedAreas -> "Affected areas"
        MetricKey.SkinSoreness -> "Skin soreness"
        MetricKey.SleepDisturbedByItching -> "Sleep disturbed by itching"
        MetricKey.SkinPhoto -> "Skin photo"
        MetricKey.Notes -> "Notes"
        MetricKey.AbdominalPain -> "Abdominal pain"
        MetricKey.Bloating -> "Bloating"
        MetricKey.StoolType -> "Stool type"
        MetricKey.BowelMovements -> "Bowel movements"
        MetricKey.Urgency -> "Urgency"
        MetricKey.HeadacheIntensity -> "Headache intensity"
        MetricKey.HeadacheDuration -> "Headache duration"
        MetricKey.Nausea -> "Nausea"
        MetricKey.LightOrSoundSensitivity -> "Light or sound sensitivity"
        MetricKey.Aura -> "Aura"
        MetricKey.Breathlessness -> "Breathlessness"
        MetricKey.Cough -> "Cough"
        MetricKey.NightTimeSymptoms -> "Night-time symptoms"
        MetricKey.RescueInhalerUse -> "Rescue inhaler use"
        MetricKey.NewBreakouts -> "New breakouts"
    }
}

private object EnglishTags : DataStrings.Tags {
    override fun tag(key: StarterTagKey): String = when (key) {
        StarterTagKey.Dairy -> "Dairy"
        StarterTagKey.Gluten -> "Gluten"
        StarterTagKey.Wheat -> "Wheat"
        StarterTagKey.Eggs -> "Eggs"
        StarterTagKey.TreeNuts -> "Tree nuts"
        StarterTagKey.Peanuts -> "Peanuts"
        StarterTagKey.Soy -> "Soy"
        StarterTagKey.Fish -> "Fish"
        StarterTagKey.Shellfish -> "Shellfish"
        StarterTagKey.RedMeat -> "Red meat"
        StarterTagKey.Poultry -> "Poultry"
        StarterTagKey.Pork -> "Pork"
        StarterTagKey.Spicy -> "Spicy"
        StarterTagKey.FriedFood -> "Fried food"
        StarterTagKey.ProcessedFood -> "Processed food"
        StarterTagKey.AddedSugar -> "Added sugar"
        StarterTagKey.Sweets -> "Sweets"
        StarterTagKey.Chocolate -> "Chocolate"
        StarterTagKey.Citrus -> "Citrus"
        StarterTagKey.Tomato -> "Tomato"
        StarterTagKey.Onion -> "Onion"
        StarterTagKey.Garlic -> "Garlic"
        StarterTagKey.Legumes -> "Legumes"
        StarterTagKey.Corn -> "Corn"
        StarterTagKey.Rice -> "Rice"
        StarterTagKey.Pasta -> "Pasta"
        StarterTagKey.Bread -> "Bread"
        StarterTagKey.Fruit -> "Fruit"
        StarterTagKey.CookedVegetables -> "Cooked vegetables"
        StarterTagKey.RawVegetables -> "Raw vegetables"
        StarterTagKey.FermentedFood -> "Fermented food"
        StarterTagKey.FastFood -> "Fast food"
        StarterTagKey.Sauces -> "Sauces"
        StarterTagKey.DairyAlternatives -> "Dairy alternatives"
        StarterTagKey.ArtificialSweeteners -> "Artificial sweeteners"
        StarterTagKey.FizzyDrinks -> "Fizzy drinks"
        StarterTagKey.Coffee -> "Coffee"
        StarterTagKey.Tea -> "Tea"
        StarterTagKey.Juice -> "Juice"
        StarterTagKey.Takeaway -> "Takeaway"
    }
}

private object EnglishTrackers : DataStrings.Trackers {
    override fun tracker(key: TrackerKey): String = when (key) {
        TrackerKey.Stress -> "Stress"
        TrackerKey.Exercise -> "Exercise"
        TrackerKey.Caffeine -> "Caffeine"
        TrackerKey.Alcohol -> "Alcohol"
        TrackerKey.Water -> "Water"
    }
}

private object EnglishUnits : DataStrings.Units {
    override fun amount(key: UnitKey, count: Int): String = "$count ${pluralEnglish(count, one(key), name(key))}"

    override fun name(key: UnitKey): String = when (key) {
        UnitKey.Movements -> "movements"
        UnitKey.Puffs -> "puffs"
        UnitKey.Spots -> "spots"
        UnitKey.Minutes -> "minutes"
        UnitKey.Drinks -> "drinks"
        UnitKey.Glasses -> "glasses"
    }

    private fun one(key: UnitKey): String = when (key) {
        UnitKey.Movements -> "movement"
        UnitKey.Puffs -> "puff"
        UnitKey.Spots -> "spot"
        UnitKey.Minutes -> "minute"
        UnitKey.Drinks -> "drink"
        UnitKey.Glasses -> "glass"
    }
}
