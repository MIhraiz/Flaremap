package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.data.illnesses.MetricKey
import com.raddware.flaremap.core.data.illnesses.TemplateKey
import com.raddware.flaremap.core.data.meals.StarterTagKey
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.localization.ArabicPlural

/** [DataStrings] in Arabic. Every text is a draft the owner reviews (plan 2026-12-10, section 6). */
internal object ArabicDataStrings : DataStrings {
    override val templates: DataStrings.Templates = ArabicTemplates
    override val tags: DataStrings.Tags = ArabicTags
    override val trackers: DataStrings.Trackers = ArabicTrackers
    override val units: DataStrings.Units = ArabicUnits
    override val export: DataStrings.Export = ArabicExportStrings
}

private object ArabicTemplates : DataStrings.Templates {
    override fun template(key: TemplateKey): String = when (key) {
        TemplateKey.Eczema -> "الإكزيما"
        TemplateKey.Ibs -> "القولون العصبي"
        TemplateKey.Migraine -> "الصداع النصفي"
        TemplateKey.Asthma -> "الربو"
        TemplateKey.Acne -> "حب الشباب"
    }

    override fun metric(key: MetricKey): String = when (key) {
        MetricKey.Itch -> "الحكة"
        MetricKey.AffectedAreas -> "المناطق المصابة"
        MetricKey.SkinSoreness -> "ألم الجلد"
        MetricKey.SleepDisturbedByItching -> "نوم متقطع بسبب الحكة"
        MetricKey.SkinPhoto -> "صورة الجلد"
        MetricKey.Notes -> "ملاحظات"
        MetricKey.AbdominalPain -> "ألم البطن"
        MetricKey.Bloating -> "الانتفاخ"
        MetricKey.StoolType -> "نوع البراز"
        MetricKey.BowelMovements -> "مرات التبرز"
        MetricKey.Urgency -> "إلحاح التبرز"
        MetricKey.HeadacheIntensity -> "شدة الصداع"
        MetricKey.HeadacheDuration -> "مدة الصداع"
        MetricKey.Nausea -> "الغثيان"
        MetricKey.LightOrSoundSensitivity -> "الحساسية للضوء أو الصوت"
        MetricKey.Aura -> "الهالة"
        MetricKey.Breathlessness -> "ضيق التنفس"
        MetricKey.Cough -> "السعال"
        MetricKey.NightTimeSymptoms -> "أعراض ليلية"
        MetricKey.RescueInhalerUse -> "استخدام بخاخ الإسعاف"
        MetricKey.NewBreakouts -> "حبوب جديدة"
    }
}

private object ArabicTags : DataStrings.Tags {
    override fun tag(key: StarterTagKey): String = when (key) {
        StarterTagKey.Dairy -> "ألبان"
        StarterTagKey.Gluten -> "غلوتين"
        StarterTagKey.Wheat -> "قمح"
        StarterTagKey.Eggs -> "بيض"
        StarterTagKey.TreeNuts -> "مكسرات"
        StarterTagKey.Peanuts -> "فول سوداني"
        StarterTagKey.Soy -> "صويا"
        StarterTagKey.Fish -> "سمك"
        StarterTagKey.Shellfish -> "قشريات بحرية"
        StarterTagKey.RedMeat -> "لحوم حمراء"
        StarterTagKey.Poultry -> "دواجن"
        StarterTagKey.Pork -> "لحم خنزير"
        StarterTagKey.Spicy -> "أطعمة حارة"
        StarterTagKey.FriedFood -> "أطعمة مقلية"
        StarterTagKey.ProcessedFood -> "أطعمة مصنعة"
        StarterTagKey.AddedSugar -> "سكر مضاف"
        StarterTagKey.Sweets -> "حلويات"
        StarterTagKey.Chocolate -> "شوكولاتة"
        StarterTagKey.Citrus -> "حمضيات"
        StarterTagKey.Tomato -> "طماطم"
        StarterTagKey.Onion -> "بصل"
        StarterTagKey.Garlic -> "ثوم"
        StarterTagKey.Legumes -> "بقوليات"
        StarterTagKey.Corn -> "ذرة"
        StarterTagKey.Rice -> "أرز"
        StarterTagKey.Pasta -> "معكرونة"
        StarterTagKey.Bread -> "خبز"
        StarterTagKey.Fruit -> "فواكه"
        StarterTagKey.CookedVegetables -> "خضار مطبوخة"
        StarterTagKey.RawVegetables -> "خضار نيئة"
        StarterTagKey.FermentedFood -> "أطعمة مخمرة"
        StarterTagKey.FastFood -> "وجبات سريعة"
        StarterTagKey.Sauces -> "صلصات"
        StarterTagKey.DairyAlternatives -> "بدائل الألبان"
        StarterTagKey.ArtificialSweeteners -> "محليات صناعية"
        StarterTagKey.FizzyDrinks -> "مشروبات غازية"
        StarterTagKey.Coffee -> "قهوة"
        StarterTagKey.Tea -> "شاي"
        StarterTagKey.Juice -> "عصير"
        StarterTagKey.Takeaway -> "طلبات خارجية"
    }
}

private object ArabicTrackers : DataStrings.Trackers {
    override fun tracker(key: TrackerKey): String = when (key) {
        TrackerKey.Stress -> "التوتر"
        TrackerKey.Exercise -> "الرياضة"
        TrackerKey.Caffeine -> "الكافيين"
        TrackerKey.Alcohol -> "الكحول"
        TrackerKey.Water -> "الماء"
    }
}

private object ArabicUnits : DataStrings.Units {
    override fun amount(key: UnitKey, count: Int): String = forms(key, count).forCount(count)

    override fun name(key: UnitKey): String = when (key) {
        UnitKey.Movements -> "مرات"
        UnitKey.Puffs -> "بخات"
        UnitKey.Spots -> "حبات"
        UnitKey.Minutes -> "دقائق"
        UnitKey.Drinks -> "مشروبات"
        UnitKey.Glasses -> "أكواب"
    }

    // Zero, many and other count with the singular; few with the plural, which is also the unit's name; one and two
    // say the number in the word.
    private fun forms(key: UnitKey, count: Int): ArabicPlural = when (key) {
        UnitKey.Movements -> counted(count, singular = "مرة", one = "مرة واحدة", two = "مرتان", plural = name(key))
        UnitKey.Puffs -> counted(count, singular = "بخة", one = "بخة واحدة", two = "بختان", plural = name(key))
        UnitKey.Spots -> counted(count, singular = "حبة", one = "حبة واحدة", two = "حبتان", plural = name(key))
        UnitKey.Minutes -> counted(count, singular = "دقيقة", one = "دقيقة واحدة", two = "دقيقتان", plural = name(key))
        UnitKey.Drinks -> counted(count, singular = "مشروب", one = "مشروب واحد", two = "مشروبان", plural = name(key))
        UnitKey.Glasses -> counted(count, singular = "كوب", one = "كوب واحد", two = "كوبان", plural = name(key))
    }

    private fun counted(count: Int, singular: String, one: String, two: String, plural: String) = ArabicPlural(
        zero = "$count $singular",
        one = one,
        two = two,
        few = "$count $plural",
        many = "$count $singular",
        other = "$count $singular",
    )
}
