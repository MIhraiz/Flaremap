package com.raddware.flaremap.feature.treatments.impl

import com.raddware.flaremap.core.data.treatments.TreatmentKind

/** [TreatmentsStrings] in Arabic, a machine draft for the owner's review (`UNVERIFIED.md`). */
internal object ArabicTreatmentsStrings : TreatmentsStrings, TreatmentsStrings.AsNeeded {
    override val title: String = "العلاجات"
    override val addTreatment: String = "إضافة علاج"
    override val empty: String = "لا علاجات بعد"
    override val updating: String = "جارٍ التحديث"
    override val didNotLoad: String = "تعذّر تحميل العلاجات"
    override val didNotUpdate: String = "لم تُحدَّث العلاجات"
    override val tryAgain: String = "إعادة المحاولة"
    override val treatmentRemoved: String = "أُزيل هذا العلاج"
    override val reload: String = "إعادة التحميل"
    override val active: String = "نشط"
    override val stopped: String = "متوقف"

    override fun kind(kind: TreatmentKind): String = when (kind) {
        TreatmentKind.Med -> "دواء"
        TreatmentKind.Cream -> "كريم"
        TreatmentKind.Supplement -> "مكمّل"
        TreatmentKind.Therapy -> "جلسة علاجية"
    }

    override val asNeeded: String = "عند الحاجة"
    override val notLinked: String = "غير مرتبط بمرض"
    override val log: TreatmentsStrings.AsNeeded get() = this

    override val now: String = "الآن"
    override val reason: String = "السبب"
    override val reasonHint: String = "اختياري"
    override val logUse: String = "تسجيل استخدام"
    override val reasonTooLong: String = "استخدم 200 حرف أو أقل"
    override val treatmentDidNotLoad: String = "تعذّر تحميل العلاج"
    override val removed: String = "أُزيل هذا العلاج"
    override val back: String = "رجوع"
    override val notSavedTitle: String = "لم يُحفظ الاستخدام"
    override val notSavedBody: String = "الوقت والسبب ما زالا هنا."
    override val notInUse: String = "هذا العلاج غير مستخدم اليوم"
    override val logged: String = "سُجِّل الاستخدام"
    override val notRemoved: String = "لم يُزَل الاستخدام"
    override val discardTitle: String = "تجاهل التغييرات؟"
    override val discardBody: String = "لن يُحفظ السبب الذي كتبته."
    override val discard: String = "تجاهل"
    override val keepEditing: String = "متابعة التحرير"
}
