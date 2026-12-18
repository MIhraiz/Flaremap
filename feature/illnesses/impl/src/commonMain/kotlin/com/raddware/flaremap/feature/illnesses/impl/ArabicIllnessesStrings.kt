package com.raddware.flaremap.feature.illnesses.impl

import com.raddware.flaremap.core.localization.isolate

/** [IllnessesStrings] in Arabic, a machine draft for the owner's review (`UNVERIFIED.md`). */
internal object ArabicIllnessesStrings : IllnessesStrings, IllnessesStrings.Samples {
    override val title: String = "الأمراض"
    override val addIllness: String = "إضافة مرض"
    override val archived: String = "المؤرشفة"
    override val today: String = "اليوم"
    override val noEntryYet: String = "لا يوجد إدخال بعد"
    override val noValue: String = "–"
    override val noValueSpoken: String = "لا قيمة"

    /** Isolated, so the band keeps its low-to-high order inside right-to-left text (S457). */
    override fun band(lower: Int, upper: Int): String = isolate("$lower–$upper")

    override fun bandSpoken(lower: Int, upper: Int): String = "من $lower إلى $upper"

    override val empty: String = "لا أمراض بعد"
    override val updating: String = "جارٍ التحديث"
    override val pickAnIllness: String = "اختر مرضًا"
    override val didNotLoad: String = "تعذّر تحميل الأمراض"
    override val templatesDidNotLoad: String = "تعذّر تحميل القوالب"
    override val templatesDidNotUpdate: String = "لم تُحدَّث القوالب"
    override val blank: String = "فارغ"

    override fun metricNames(names: List<String>): String = names.joinToString("، ")

    override val tryAgain: String = "حاول مرة أخرى"
    override val didNotUpdate: String = "لم تُحدَّث قائمة الأمراض"
    override val illnessRemoved: String = "أُزيل هذا المرض"
    override val reload: String = "إعادة التحميل"
    override val dayChangedTitle: String = "يوم جديد"
    override val dayChangedBody: String = "بدأ يوم جديد، فأصبحت القائمة تعرض قيم اليوم."
    override val dayChangedOk: String = "حسنًا"
    override val close: String = "إغلاق"
    override val samples: IllnessesStrings.Samples = this
    override val eczema: String = "الإكزيما"
    override val migraine: String = "الصداع النصفي"
    override val asthma: String = "الربو"
}
