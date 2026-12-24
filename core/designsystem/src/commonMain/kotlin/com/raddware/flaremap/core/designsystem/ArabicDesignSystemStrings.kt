package com.raddware.flaremap.core.designsystem

import com.raddware.flaremap.core.localization.ArabicPlural
import com.raddware.flaremap.core.localization.isolate

/** [DesignSystemStrings] in Arabic. */
internal object ArabicDesignSystemStrings : DesignSystemStrings {
    override val sampleAction: String = "حفظ"
    override val sampleField: String = "الاسم"
    override val sampleValue: String = "آدا"
    override val sampleSwitch: String = "التذكيرات"
    override val sampleLoading: String = "جارٍ التحميل"
    override val sampleTitle: String = "عناصر تجريبية"
    override val sampleBack: String = "رجوع"
    override val sampleRowTitle: String = "عيّنة العنبر"
    override val sampleRowTitleSecond: String = "عيّنة البتولا"
    override val sampleRowLine: String = "سطر قصير من نص تجريبي"
    override val sampleCardText: String =
        "هذا نص تجريبي للعنصر الأول. يمتد إلى سطرين أو ثلاثة لتُظهر البطاقة كيف يلتف النص. لا شيء منه بيانات حقيقية."
    override val sampleUpdating: String = "جارٍ التحديث"
    override val sampleBannerTitle: String = "حدث عطل"
    override val sampleBannerLine: String = "IllegalStateException: sample failure"
    override val sampleBannerDismiss: String = "إخفاء"
    override val sampleDetails: String = "التفاصيل"
    override val sampleSheetTitle: String = "سجل العطل"
    override val sampleClose: String = "إغلاق"
    override val dragHandle: String = "مقبض السحب"
    override val moveUp: String = "نقل للأعلى"
    override val moveDown: String = "نقل للأسفل"
    override val sampleTrace: String = "تتبّع المكدّس"
    override val sampleCopy: String = "نسخ"
    override val sampleCopied: String = "تم النسخ"
    override val sampleCopyFailed: String = "تعذّر النسخ"
    override val sampleNavToday: String = "اليوم"
    override val sampleNavIllnesses: String = "الأمراض"
    override val sampleNavInsights: String = "الرؤى"
    override val sampleQuickLog: String = "تسجيل سريع"
    override val sampleLog: String = "تسجيل"
    override val sampleProgress: String = "2 من 6"
    override val sampleProgressSpoken: String = "الخطوة 2 من 6"
    override val samplePeople: String = "الأشخاص"
    override val sampleLoggedToday: String = "سُجِّل اليوم"
    override val sampleNotYetToday: String = "لم يُسجَّل اليوم بعد"
    override val sampleMetric: String = "الحكة"
    override val sampleYes: String = "نعم"
    override val sampleNo: String = "لا"
    override val sampleOther: String = "أخرى"

    override fun sampleDuration(minutes: Int): String = when {
        minutes < MINUTES_PER_HOUR -> "$minutes د"
        minutes % MINUTES_PER_HOUR == 0 -> "${minutes / MINUTES_PER_HOUR} س"
        else -> "${minutes / MINUTES_PER_HOUR} س ${minutes % MINUTES_PER_HOUR} د"
    }

    override val sampleFewer: String = "أقل بواحد"
    override val sampleMore: String = "أكثر بواحد"
    override val sampleNoValue: String = "لا قيمة"
    override val sampleUnit: String = "أكواب"

    override fun sampleCountValue(count: Int): String = ArabicPlural(
        zero = "$count كوب",
        one = "كوب واحد",
        two = "كوبان",
        few = "$count أكواب",
        many = "$count كوبًا",
        other = "$count كوب",
    ).forCount(count)

    override fun sampleBristolType(type: Int): String = "النوع $type على مقياس بريستول"

    override val sampleNone: String = "لا شيء"

    override fun sampleSeverityValue(value: Int): String = "الشدة $value من 10"

    override fun sampleSeverityBand(lower: Int, upper: Int): String = "الشدة من $lower إلى $upper"

    override val sampleLevelName: String = "التوتر"

    override fun sampleLevel(level: Int): String = "التوتر، المستوى $level من 5"

    override val sampleLowestLevel: String = "هادئ"
    override val sampleHighestLevel: String = "متوتر جدًا"
    override val sampleCounterName: String = "الكافيين"
    override val sampleCounterFewer: String = "الكافيين، أقل بواحد"
    override val sampleCounterMore: String = "الكافيين، أكثر بواحد"

    override fun sampleCounter(count: Int): String = "الكافيين، $count"

    override val sampleHours: String = "ساعات"
    override val sampleMinutes: String = "دقائق"
    override val sampleHoursError: String = "الساعات من 0 إلى 23"
    override val sampleMinutesError: String = "الدقائق من 0 إلى 59"
    override val sampleTooShortError: String = "أدخل دقيقة واحدة أو أكثر"
    override val sampleDurationPlaceholder: String = "0"

    override val sampleClear: String = "مسح"

    override fun sampleClearMetric(name: String): String = "مسح $name"

    override val sampleFromLastEntry: String = "من آخر إدخال"

    override val sampleNote: String = "ملاحظة"

    override fun twelveHourTime(hour: Int, minute: Int, isPm: Boolean): String =
        "$hour:${minute.toString().padStart(2, '0')} ${if (isPm) "م" else "ص"}"

    override val sampleTreatmentName: String = "كريم هيدروكورتيزون"

    override val sampleTreatmentLine: String = "كريم · 8:00 ص، 8:00 م"

    override val sampleAsNeededLine: String = "دواء · عند الحاجة"

    override val sampleActive: String = "نشط"

    override val sampleStopped: String = "متوقف"

    override val sampleNotLinked: String = "غير مرتبط بمرض"
    override val sampleRingSpoken: String = "تم 3 من 4 تسجيلات"
    override val sampleSparklineSummary: String = "الإكزيما، آخر 7 أيام، بين 2 و5، الآن 4"
    override fun confidenceWord(confidence: AppConfidence): String = when (confidence) {
        AppConfidence.Low -> "منخفضة"
        AppConfidence.Medium -> "متوسطة"
        AppConfidence.High -> "عالية"
    }

    override fun confidenceSpoken(confidence: AppConfidence): String = "الثقة ${confidenceWord(confidence)}"

    override val sampleEvidenceSummary: String = "من 6 إلى 24 ساعة: تلاها يوم أسوأ في 9 من 12 مرة"

    override val sampleEntryTime: String = "وقت الإدخال"

    override val dateTime: DesignSystemStrings.DateTime = ArabicDateTime

    override val sampleRingLabel: String = "التسجيلات"
    override val appLogo: String = "Flaremap"
}

/** [DesignSystemStrings.DateTime] in Arabic. */
internal object ArabicDateTime : DesignSystemStrings.DateTime {
    private val months = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
    )
    private val weekdays = listOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")

    override val dateTab: String = "التاريخ"
    override val timeTab: String = "الوقت"
    override val now: String = "الآن"
    override val cancel: String = "إلغاء"
    override val apply: String = "تطبيق"

    override fun monthAndYear(month: Int, year: Int): String = "${months[month - 1]} $year"

    override fun wholeDay(weekday: Int, day: Int, month: Int, year: Int): String =
        "${weekdays[weekday - 1]}، $day ${months[month - 1]} $year"

    override fun dayAndTime(day: Int, month: Int, year: Int?, time: String): String {
        val date = "$day ${months[month - 1]}"
        return if (year == null) "$date، ${isolate(time)}" else "$date $year، ${isolate(time)}"
    }
}
