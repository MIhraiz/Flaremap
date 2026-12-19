package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.data.checkin.BodyRegion
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.inventory.ExportColumn
import com.raddware.flaremap.core.data.inventory.ExportWord
import com.raddware.flaremap.core.data.meals.Portion
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.sleep.DayKind
import com.raddware.flaremap.core.data.sleep.SleepTag
import com.raddware.flaremap.core.data.treatments.DoseStatus
import com.raddware.flaremap.core.data.treatments.TreatmentKind
import com.raddware.flaremap.core.localization.isolate

/** [DataStrings.Export] in Arabic. Every text is a draft the owner reviews (S897). */
internal object ArabicExportStrings : DataStrings.Export {
    override val kinds: DataStrings.ExportKinds = ArabicExportKinds

    override fun column(key: ExportColumn): String = when (key) {
        ExportColumn.Person -> "الشخص"
        ExportColumn.Relation -> "الصلة"
        ExportColumn.Hidden -> "مخفي"
        ExportColumn.Added -> "تاريخ الإضافة"
        ExportColumn.Illness -> "المرض"
        ExportColumn.Archived -> "تاريخ الأرشفة"
        ExportColumn.Metric -> "المقياس"
        ExportColumn.Type -> "النوع"
        ExportColumn.Unit -> "الوحدة"
        ExportColumn.Direction -> "الأفضل"
        ExportColumn.Required -> "مطلوب في التسجيل اليومي"
        ExportColumn.Retired -> "متوقف منذ"
        ExportColumn.Date -> "التاريخ"
        ExportColumn.Time -> "الوقت"
        ExportColumn.Item -> "البند"
        ExportColumn.Value -> "القيمة"
        ExportColumn.Meal -> "الوجبة"
        ExportColumn.Portion -> "الحصة"
        ExportColumn.Tags -> "الوسوم"
        ExportColumn.Drinks -> "المشروبات"
        ExportColumn.EatingOut -> "خارج المنزل"
        ExportColumn.Start -> "البداية"
        ExportColumn.End -> "النهاية"
        ExportColumn.Minutes -> "الدقائق"
        ExportColumn.Quality -> "الجودة (من 1 إلى 5)"
        ExportColumn.Wakings -> "مرات الاستيقاظ"
        ExportColumn.WokeBecauseOf -> "سبب الاستيقاظ"
        ExportColumn.DayType -> "نوع اليوم"
        ExportColumn.Treatment -> "العلاج"
        ExportColumn.DoseNote -> "ملاحظة الجرعة"
        ExportColumn.Illnesses -> "الأمراض"
        ExportColumn.AsNeeded -> "عند الحاجة"
        ExportColumn.StartDate -> "تاريخ البدء"
        ExportColumn.StopDate -> "تاريخ التوقف"
        ExportColumn.ScheduledTime -> "الوقت المجدول"
        ExportColumn.Status -> "الحالة"
        ExportColumn.MarkedAt -> "وقت التسجيل"
        ExportColumn.Reason -> "السبب"
    }

    override fun word(key: ExportWord): String = when (key) {
        ExportWord.Yes -> "نعم"
        ExportWord.No -> "لا"
        ExportWord.Night -> "نوم الليل"
        ExportWord.Nap -> "قيلولة"
        ExportWord.CheckInNote -> "ملاحظة التسجيل"
        ExportWord.Travel -> "سفر"
        ExportWord.StressFlag -> "يوم مرهق"
    }

    override fun regionSeverity(region: String, severity: Int): String = "$region $severity"

    override fun trackerAmount(tracker: String, unit: UnitKey?, count: Int): String {
        val amount = unit?.let { ArabicDataStrings.units.amount(it, count) } ?: count.toString()
        return "$tracker: $amount"
    }

    override fun list(items: List<String>): String =
        items.singleOrNull() ?: items.joinToString("; ", transform = ::isolate)

    override fun region(key: BodyRegion): String = when (key) {
        BodyRegion.FrontHead -> "الرأس (من الأمام)"
        BodyRegion.FrontNeck -> "الرقبة (من الأمام)"
        BodyRegion.FrontLeftShoulder -> "الكتف الأيسر (من الأمام)"
        BodyRegion.FrontRightShoulder -> "الكتف الأيمن (من الأمام)"
        BodyRegion.FrontLeftUpperArm -> "العضد الأيسر (من الأمام)"
        BodyRegion.FrontRightUpperArm -> "العضد الأيمن (من الأمام)"
        BodyRegion.FrontLeftForearm -> "الساعد الأيسر (من الأمام)"
        BodyRegion.FrontRightForearm -> "الساعد الأيمن (من الأمام)"
        BodyRegion.FrontLeftHand -> "اليد اليسرى (من الأمام)"
        BodyRegion.FrontRightHand -> "اليد اليمنى (من الأمام)"
        BodyRegion.FrontLeftThigh -> "الفخذ الأيسر (من الأمام)"
        BodyRegion.FrontRightThigh -> "الفخذ الأيمن (من الأمام)"
        BodyRegion.FrontLeftLowerLeg -> "الساق اليسرى (من الأمام)"
        BodyRegion.FrontRightLowerLeg -> "الساق اليمنى (من الأمام)"
        BodyRegion.FrontLeftFoot -> "القدم اليسرى (من الأمام)"
        BodyRegion.FrontRightFoot -> "القدم اليمنى (من الأمام)"
        BodyRegion.FrontFace -> "الوجه"
        BodyRegion.FrontChest -> "الصدر"
        BodyRegion.FrontAbdomen -> "البطن"
        BodyRegion.FrontPelvis -> "الحوض"
        BodyRegion.BackHead -> "الرأس (من الخلف)"
        BodyRegion.BackNeck -> "الرقبة (من الخلف)"
        BodyRegion.BackLeftShoulder -> "الكتف الأيسر (من الخلف)"
        BodyRegion.BackRightShoulder -> "الكتف الأيمن (من الخلف)"
        BodyRegion.BackLeftUpperArm -> "العضد الأيسر (من الخلف)"
        BodyRegion.BackRightUpperArm -> "العضد الأيمن (من الخلف)"
        BodyRegion.BackLeftForearm -> "الساعد الأيسر (من الخلف)"
        BodyRegion.BackRightForearm -> "الساعد الأيمن (من الخلف)"
        BodyRegion.BackLeftHand -> "اليد اليسرى (من الخلف)"
        BodyRegion.BackRightHand -> "اليد اليمنى (من الخلف)"
        BodyRegion.BackLeftThigh -> "الفخذ الأيسر (من الخلف)"
        BodyRegion.BackRightThigh -> "الفخذ الأيمن (من الخلف)"
        BodyRegion.BackLeftLowerLeg -> "الساق اليسرى (من الخلف)"
        BodyRegion.BackRightLowerLeg -> "الساق اليمنى (من الخلف)"
        BodyRegion.BackLeftFoot -> "القدم اليسرى (من الخلف)"
        BodyRegion.BackRightFoot -> "القدم اليمنى (من الخلف)"
        BodyRegion.BackUpperBack -> "أعلى الظهر"
        BodyRegion.BackLowerBack -> "أسفل الظهر"
        BodyRegion.BackButtocks -> "الأرداف"
    }
}

private object ArabicExportKinds : DataStrings.ExportKinds {
    override fun relation(key: Relation): String = when (key) {
        Relation.Me -> "أنا"
        Relation.CaredFor -> "شخص أرعاه"
    }

    override fun metricType(key: MetricType): String = when (key) {
        MetricType.Scale -> "مقياس من 0 إلى 10"
        MetricType.YesNo -> "نعم أو لا"
        MetricType.Count -> "عدد"
        MetricType.Duration -> "مدة"
        MetricType.Bristol -> "مقياس بريستول"
        MetricType.BodyArea -> "منطقة من الجسم"
        MetricType.Photo -> "صورة"
        MetricType.Note -> "ملاحظة"
    }

    override fun direction(key: MetricDirection): String? = when (key) {
        MetricDirection.Lower -> "الأقل"
        MetricDirection.Higher -> "الأعلى"
        MetricDirection.None -> null
    }

    override fun portion(key: Portion): String = when (key) {
        Portion.Small -> "صغيرة"
        Portion.Medium -> "متوسطة"
        Portion.Large -> "كبيرة"
    }

    override fun sleepTag(key: SleepTag): String = when (key) {
        SleepTag.LateMeal -> "وجبة متأخرة"
        SleepTag.Screens -> "شاشات"
        SleepTag.Caffeine -> "كافيين"
    }

    override fun dayKind(key: DayKind): String = when (key) {
        DayKind.Work -> "يوم عمل"
        DayKind.Free -> "يوم راحة"
    }

    override fun treatmentKind(key: TreatmentKind): String = when (key) {
        TreatmentKind.Med -> "دواء"
        TreatmentKind.Cream -> "كريم"
        TreatmentKind.Supplement -> "مكمل غذائي"
        TreatmentKind.Therapy -> "علاج طبيعي"
    }

    override fun doseStatus(key: DoseStatus): String = when (key) {
        DoseStatus.Taken -> "أُخذت"
        DoseStatus.Skipped -> "لم تؤخذ"
    }
}
