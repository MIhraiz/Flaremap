package com.raddware.flaremap.feature.checkin.impl

import com.raddware.flaremap.core.localization.isolate

private const val MINUTES_PER_HOUR = 60

/** [CheckInStrings] in Arabic, a machine draft for the owner's review (`docs/UNVERIFIED.md`). */
internal object ArabicCheckInStrings : CheckInStrings {
    override val title: String = "التسجيل"
    override val howAreYou: String = "كيف حالك؟"

    override fun howIs(person: String): String = "كيف حال ${isolate(person)}؟"

    override val sameAsLastTime: String = "مثل المرة السابقة"
    override val fromLastEntry: String = "من آخر تسجيل"
    override val save: String = "حفظ"
    override val saving: String = "جارٍ الحفظ"
    override val empty: String = "لا أمراض بعد"
    override val addIllness: String = "إضافة مرض"
    override val didNotLoad: String = "تعذّر تحميل التسجيل"
    override val tryAgain: String = "حاول مرة أخرى"
    override val personRemoved: String = "أُزيل هذا الشخص"
    override val close: String = "إغلاق"
    override val dismiss: String = "إغلاق"
    override val saveFailed: String = "تعذّر الحفظ، لكن ما أدخلته ما زال هنا."

    override fun entryTaken(illness: String): String = "${isolate(illness)}: يوجد تسجيل لهذا اليوم. ألغِ تحديده للحفظ."

    override val didNotUpdate: String = "لم يُحدَّث التسجيل"
    override val discardTitle: String = "تجاهل التغييرات؟"
    override val discardBody: String = "لن يُحفظ ما أدخلته في هذا التسجيل."
    override val keepEditing: String = "متابعة التحرير"
    override val discard: String = "تجاهل"
    override val lateNotSaved: String = "لم يُحفظ التسجيل"
    override val lateEntryTaken: String = "لم يُحفظ التسجيل: لأحد الأمراض تسجيل في ذلك اليوم"
    override val latePersonGone: String = "لم يُحفظ التسجيل: أُزيل الشخص"
    override val inputs: CheckInStrings.Inputs = ArabicCheckInInputs
    override val samples: CheckInStrings.Samples = ArabicCheckInSamples
}

private object ArabicCheckInInputs : CheckInStrings.Inputs {
    override val clear: String = "مسح"

    override fun clearMetric(metric: String): String = "مسح ${isolate(metric)}"

    override val noValue: String = "لا قيمة"
    override val none: String = "لا شيء"
    override val lower: String = "أقل"
    override val higher: String = "أعلى"

    override fun severity(value: Int): String = "الشدة $value من 10"

    override fun severityBand(lower: Int, upper: Int): String = "الشدة من $lower إلى $upper"

    override val yes: String = "نعم"
    override val no: String = "لا"
    override val otherDuration: String = "أخرى"

    override fun duration(minutes: Int): String = when {
        minutes < MINUTES_PER_HOUR -> "$minutes د"
        minutes % MINUTES_PER_HOUR == 0 -> "${minutes / MINUTES_PER_HOUR} س"
        else -> "${minutes / MINUTES_PER_HOUR} س ${minutes % MINUTES_PER_HOUR} د"
    }

    override val fewer: String = "أقل بواحد"
    override val more: String = "أكثر بواحد"

    override fun count(count: Int, unit: String?): String = if (unit == null) "$count" else "$count ${isolate(unit)}"

    override fun bristolType(type: Int): String = "النوع $type على مقياس بريستول"

    override val note: String = "ملاحظة"
}

private object ArabicCheckInSamples : CheckInStrings.Samples {
    override val person: String = "سامي"
    override val eczema: String = "الإكزيما"
    override val ibs: String = "القولون العصبي"
    override val itch: String = "الحكة"
    override val sleptWell: String = "نوم جيد"
    override val showers: String = "الاستحمام"
    override val showersUnit: String = "مرات"
    override val scratching: String = "الحك"
    override val notes: String = "ملاحظات"
    override val noteText: String = "جفاف في الجلد بعد السباحة"
    override val stool: String = "البراز"
}
