package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.localization.ArabicPlural
import com.raddware.flaremap.core.localization.isolate

/** Onboarding's Arabic texts (onboarding drafts; a machine draft for the owner to check). */
internal object ArabicOnboardingStrings : OnboardingStrings {
    override val back: String = "رجوع"
    override val next: String = "التالي"
    override val skip: String = "تخطٍّ"
    override val start: String = "ابدأ"
    override val tryAgain: String = "حاول مرة أخرى"
    override val didNotLoad: String = "تعذّر تحميل إعدادك"
    override val didNotSave: String = "تعذّر حفظ هذه الخطوة"
    override val nameTitle: String = "لمن هذا؟"
    override val illnessesTitle: String = "ماذا تريد أن تتابع؟"
    override val illnessesLine: String = "اختر واحدًا أو أكثر. يمكنك تغيير ذلك لاحقًا."
    override val metricsTitle: String = "ما الذي تريد تسجيله؟"
    override val trackersTitle: String = "ماذا تريد أن تتابع أيضًا؟"
    override val workDaysTitle: String = "ما أيام العمل أو المدرسة؟"
    override val workDaysLine: String = "اتركها فارغة إن كانت كل الأيام إجازة."
    override val reminderTitle: String = "متى نذكّرك؟"
    override val reminderLine: String = "المساء مناسب لمعظم الناس."
    override val me: String = "أنا"
    override val someoneICareFor: String = "شخص أرعاه"
    override val nameLabel: String = "الاسم"
    override val other: String = "مرض آخر"
    override val illnessNameLabel: String = "اسم المرض"
    override val required: String = "مطلوب"
    override val notRequired: String = "غير مطلوب"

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

    override fun illnessesKept(names: List<String>): String {
        val listed = joined(names.map(::isolate))
        return ArabicPlural(
            zero = "تبقى الأمراض لأنّ لها سجلات بالفعل.",
            one = "يبقى $listed لأنّ له سجلات بالفعل.",
            two = "يبقى $listed لأنّ لهما سجلات بالفعل.",
            few = "تبقى $listed لأنّ لها سجلات بالفعل.",
            many = "تبقى $listed لأنّ لها سجلات بالفعل.",
            other = "تبقى $listed لأنّ لها سجلات بالفعل.",
        ).forCount(names.size)
    }

    // "A، B وC": the last name joined with "و".
    private fun joined(names: List<String>): String = if (names.size < 2) {
        names.joinToString("")
    } else {
        "${names.dropLast(1).joinToString("، ")} و${names.last()}"
    }

    override fun weekday(day: Weekday): String = when (day) {
        Weekday.Monday -> "الاثنين"
        Weekday.Tuesday -> "الثلاثاء"
        Weekday.Wednesday -> "الأربعاء"
        Weekday.Thursday -> "الخميس"
        Weekday.Friday -> "الجمعة"
        Weekday.Saturday -> "السبت"
        Weekday.Sunday -> "الأحد"
    }

    override fun count(step: Int, of: Int): String = "$step من $of"

    override fun spokenCount(step: Int, of: Int): String = "الخطوة $step من $of"
}
