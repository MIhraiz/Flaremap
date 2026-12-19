package com.raddware.flaremap.feature.illnesses.impl

import com.raddware.flaremap.core.localization.isolate

/** [IllnessesStrings.MetricEditor] in Arabic, a machine draft for the owner's review (`UNVERIFIED.md`). */
internal object ArabicMetricEditorStrings : IllnessesStrings.MetricEditor {
    override val loadingTitle: String = "المقياس"
    override val newTitle: String = "مقياس جديد"
    override val editTitle: String = "تعديل المقياس"
    override val nameTaken: String = "يوجد مقياس آخر بهذا الاسم."
    override val typeLabel: String = "النوع"
    override val unitLabel: String = "الوحدة"
    override val inChartsLabel: String = "في الرسوم البيانية"
    override val lowerIsBetter: String = "الأقل أفضل"
    override val higherIsBetter: String = "الأعلى أفضل"
    override val requiredInCheckIn: String = "مطلوب في التسجيل اليومي"
    override val earlierEntriesKeepType: String = "تحتفظ السجلات السابقة بالنوع الذي سُجّلت به."
    override val earlierEntriesKeepUnit: String = "تحتفظ السجلات السابقة بالوحدة التي سُجّلت بها."
    override val removeMetric: String = "إزالة المقياس"

    override fun removeTitle(name: String): String = "إزالة ${isolate(name)}؟"

    override val removeBody: String = "تبقى سجلاته."
    override val remove: String = "إزالة"
    override val discardBody: String = "لن تُحفظ تغييراتك على هذا المقياس."
    override val requestLostTitle: String = "لا يمكن تعديل هذا المقياس الآن"
    override val requestLostBody: String = "افتحه مرة أخرى من المرض."
    override val ok: String = "حسنًا"
}
