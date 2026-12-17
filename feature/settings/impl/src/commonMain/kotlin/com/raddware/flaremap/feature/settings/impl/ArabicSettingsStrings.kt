package com.raddware.flaremap.feature.settings.impl

import com.raddware.flaremap.core.localization.isolate

/** [SettingsStrings] in Arabic, a machine draft for the owner's review (`docs/UNVERIFIED.md`). */
internal object ArabicSettingsStrings : SettingsStrings {
    override val title: String = "الإعدادات"
    override val back: String = "رجوع"
    override val tryAgain: String = "حاول مرة أخرى"
    override val didNotLoad: String = "تعذّر تحميل الإعدادات"
    override val didNotUpdate: String = "لم تُحدَّث الإعدادات"
    override val appearance: String = "المظهر"
    override val haptics: String = "الاهتزاز"
    override val about: String = "حول التطبيق"
    override val theme: String = "السمة"
    override val themeSystem: String = "النظام"
    override val themeLight: String = "فاتحة"
    override val themeDark: String = "داكنة"
    override val followsDevice: String = "يتبع إعداد الجهاز"
    override val language: String = "اللغة"
    override val languageSystem: String = "لغة النظام"
    override val close: String = "إغلاق"
    override val displaySize: String = "حجم العرض"
    override val displaySizeAutomatic: String = "تلقائي"
    override val displaySizeAutomaticLine: String = "مضغوط مع الفأرة، افتراضي مع اللمس"
    override val displaySizeCompact: String = "مضغوط"
    override val displaySizeDefault: String = "افتراضي"
    override val motion: String = "الحركة"
    override val motionSystem: String = "النظام"
    override val motionReduced: String = "مخفّفة"
    override val motionFull: String = "كاملة"
    override val motionHelper: String = "يتبع إعداد تقليل الحركة في الجهاز؛ ووضع النوبة يقلّل الحركة دائمًا"
    override val trackers: String = "المتتبعات"
    override val trackersLine: String = "تظهر المتتبعات المفعّلة في تسجيل الحالة."
    override val trackersDidNotLoad: String = "تعذّر تحميل المتتبعات"
    override val hapticsDidNotTurnOn: String = "تعذّر تشغيل الاهتزاز"
    override val hapticsDidNotTurnOff: String = "تعذّر إيقاف الاهتزاز"
    override val appName: String = isolate("Flaremap")
    override val aboutLine: String = "${isolate("Flaremap")} أداة تتبّع شخصية. ليست نصيحة طبية ولا تُشخّص الأمراض."
    override val licences: String = "تراخيص المصادر المفتوحة"

    override fun didNotChange(setting: String, value: String): String =
        "تعذّر تغيير ${isolate(setting)} إلى ${isolate(value)}"

    override fun trackersOf(person: String): String = "متتبعات ${isolate(person)}"

    override fun trackerDidNotTurnOn(tracker: String): String = "تعذّر تشغيل ${isolate(tracker)}"

    override fun trackerDidNotTurnOff(tracker: String): String = "تعذّر إيقاف ${isolate(tracker)}"

    override fun version(version: String): String = "الإصدار ${isolate(version)}"
}
