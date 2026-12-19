package com.raddware.flaremap.feature.illnesses.impl

import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.localization.isolate
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape

/** [IllnessesStrings] in Arabic, a machine draft for the owner's review (`UNVERIFIED.md`). */
internal object ArabicIllnessesStrings : IllnessesStrings, IllnessesStrings.Samples, IllnessesStrings.Editor {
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
    override val itch: String = "الحكة"
    override val redness: String = "الاحمرار"
    override val sleep: String = "النوم"
    override val puffs: String = "بخات"

    override val metricEditor: IllnessesStrings.MetricEditor = ArabicMetricEditorStrings
    override val editor: IllnessesStrings.Editor = this
    override val newTitle: String = "مرض جديد"
    override val editTitle: String = "تعديل المرض"
    override val archivedTitle: String = "مرض مؤرشف"
    override val nameLabel: String = "الاسم"
    override val colourLabel: String = "اللون"
    override val shapeLabel: String = "الشكل"

    override fun accentName(accent: Accent): String = when (accent) {
        Accent.Terracotta -> "قرميدي"
        Accent.Olive -> "زيتوني"
        Accent.Violet -> "بنفسجي"
        Accent.Blue -> "أزرق"
        Accent.Rose -> "وردي"
        Accent.Mustard -> "خردلي"
        Accent.SeaGreen -> "أخضر بحري"
    }

    override fun shapeName(shape: IdentityShape): String = when (shape) {
        IdentityShape.Square -> "مربع"
        IdentityShape.Arch -> "قوس"
        IdentityShape.Pill -> "كبسولة"
        IdentityShape.Diamond -> "معيّن"
    }

    override val metricsHeading: String = "المقاييس"
    override val noMetrics: String = "لا مقاييس بعد. أضف مقياسًا لتتابعه في التسجيل اليومي."

    override fun metricLine(type: MetricType, direction: MetricDirection, unit: String?): String {
        val kind = when (type) {
            MetricType.Scale -> "مقياس من 0 إلى 10"
            MetricType.YesNo -> "نعم أو لا"
            MetricType.Count -> if (unit == null) "عدد" else "عدد بوحدة ${isolate(unit)}"
            MetricType.Duration -> "مدة"
            MetricType.Bristol -> "مقياس بريستول"
            MetricType.BodyArea -> "منطقة من الجسم"
            MetricType.Photo -> "صورة"
            MetricType.Note -> "ملاحظة"
        }
        return when (direction) {
            MetricDirection.Lower -> "$kind · الأقل أفضل"
            MetricDirection.Higher -> "$kind · الأعلى أفضل"
            MetricDirection.None -> kind
        }
    }

    override fun reorder(metric: String): String = "إعادة ترتيب ${isolate(metric)}"

    override fun requiredInCheckIn(metric: String): String = "${isolate(metric)} مطلوب في التسجيل اليومي"

    override val addMetric: String = "إضافة مقياس"
    override val goodDay: String = "اليوم الجيد هو ما كان أقل من المعتاد لديك."
    override val flareThreshold: String = "حد النوبة"

    override fun suggestedAtOrHigher(level: Int): String = "المقترح $level أو أعلى"

    override val save: String = "حفظ"
    override val saving: String = "جارٍ الحفظ"
    override val archiveIllness: String = "أرشفة المرض"

    override fun archiveTitle(name: String): String = "أرشفة ${isolate(name)}؟"

    override val archiveBody: String =
        "سيختفي من القائمة ومن التسجيل اليومي. تبقى سجلاته، ويمكنك استعادته من المؤرشفة."
    override val archive: String = "أرشفة"
    override val cancel: String = "إلغاء"
    override val archivedLine: String = "هذا المرض مؤرشف. استعده لتعدّله أو تسجّل له."
    override val restore: String = "استعادة"
    override val discardTitle: String = "تجاهل التغييرات؟"
    override val discardBody: String = "لن تُحفظ تغييراتك على هذا المرض."
    override val keepEditing: String = "متابعة التحرير"
    override val discard: String = "تجاهل"
    override val dismiss: String = "إغلاق"
    override val saveFailed: String = "تعذّر الحفظ، لكن تغييراتك ما زالت هنا."
    override val nameMissing: String = "أدخل اسمًا."

    override fun metricNameRepeated(name: String): String = "مقياسان باسم ${isolate(name)}. أعد تسمية أحدهما."

    override val archiveFailed: String = "تعذّرت أرشفة هذا المرض."
    override val restoreFailed: String = "تعذّرت استعادة هذا المرض."
    override val illnessDidNotUpdate: String = "لم يُحدَّث هذا المرض"
    override val illnessDidNotLoad: String = "تعذّر تحميل المرض"
    override val templateGone: String = "لم يعد هذا القالب متاحًا"
}
