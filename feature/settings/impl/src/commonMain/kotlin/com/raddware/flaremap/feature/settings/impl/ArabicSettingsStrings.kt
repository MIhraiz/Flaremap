package com.raddware.flaremap.feature.settings.impl

import com.raddware.flaremap.core.localization.ArabicPlural
import com.raddware.flaremap.core.localization.groupedNumber
import com.raddware.flaremap.core.localization.isolate

/** The end of the lock-off dialog's line, after who will show again. */
private const val SHOW_AGAIN = "مجددًا في المبدّل وفي صفحة اليوم."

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
    override val privacy: SettingsStrings.Privacy = ArabicPrivacy
    override val stored: SettingsStrings.Stored = ArabicStored
    override val logs: SettingsStrings.Logs = ArabicLogs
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

/** [SettingsStrings.Privacy] in Arabic. */
private object ArabicPrivacy : SettingsStrings.Privacy {
    override val title: String = "الخصوصية والقفل"
    override val lockOn: String = "القفل مفعّل"
    override val lockOff: String = "القفل متوقف"
    override val appLock: String = "قفل التطبيق"
    override val appLockLine: String = "فتح القفل الخاص بالجهاز"
    override val lockAfter: String = "القفل بعد"
    override val lockAtOnce: String = "فورًا"
    override val lockOneMinute: String = "دقيقة"
    override val lockFiveMinutes: String = "5 دقائق"
    override val lockFifteenMinutes: String = "15 دقيقة"
    override val maskPreview: String = "إخفاء معاينة التطبيق"
    override val maskLineScreenshots: String = "يُخفي ${isolate("Flaremap")} في مبدّل التطبيقات ويمنع لقطات الشاشة"
    override val maskLineSwitcher: String = "يُخفي ${isolate("Flaremap")} في مبدّل التطبيقات"
    override val hiddenPeople: String = "الأشخاص المخفيّون"
    override val hiddenPeopleLine: String = "لا يظهر الأشخاص المخفيّون إلا بعد فتح القفل."
    override val hidden: String = "مخفي"
    override val lockNotAvailable: String = "قفل التطبيق غير متاح على هذا الجهاز."
    override val lockNoCredential: String = "اضبط قفل شاشة على هذا الجهاز لاستخدام قفل التطبيق."
    override val privacyDidNotLoad: String = "تعذّر تحميل إعدادات الخصوصية"
    override val lockOffTitle: String = "إيقاف القفل؟"
    override val turnOffLock: String = "إيقاف القفل"
    override val keepLockOn: String = "إبقاء القفل"
    override val unlockToTurnOn: String = "تشغيل قفل التطبيق"
    override val unlockToTurnOff: String = "إيقاف قفل التطبيق"
    override val noScreenLock: String = "لا يوجد قفل شاشة على هذا الجهاز"
    override val lockNotAvailableToast: String = "قفل التطبيق غير متاح على هذا الجهاز"

    override fun lockOffOne(person: String): String = "سيظهر ${isolate(person)} $SHOW_AGAIN"

    override fun lockOffTwo(first: String, second: String): String =
        "سيظهر ${isolate(first)} و${isolate(second)} $SHOW_AGAIN"

    override fun lockOffMany(count: Int): String = ArabicPlural(
        zero = "لن يظهر أحد $SHOW_AGAIN",
        one = "سيظهر شخص واحد $SHOW_AGAIN",
        two = "سيظهر شخصان $SHOW_AGAIN",
        few = "سيظهر $count أشخاص $SHOW_AGAIN",
        many = "سيظهر $count شخصًا $SHOW_AGAIN",
        other = "سيظهر $count شخص $SHOW_AGAIN",
    ).forCount(count)

    override fun switchDidNotTurnOn(setting: String): String = "تعذّر تشغيل ${isolate(setting)}"

    override fun switchDidNotTurnOff(setting: String): String = "تعذّر إيقاف ${isolate(setting)}"

    override fun personNotHidden(person: String): String = "تعذّر إخفاء ${isolate(person)}"

    override fun personNotShown(person: String): String = "تعذّر إظهار ${isolate(person)}"
}

/** [SettingsStrings.Stored] in Arabic. */
private object ArabicStored : SettingsStrings.Stored {
    override val title: String = "البيانات المخزّنة"
    override val people: String = "الأشخاص"
    override val illnesses: String = "الأمراض"
    override val checkIns: String = "التسجيلات اليومية"
    override val meals: String = "الوجبات"
    override val sleep: String = "النوم"
    override val treatments: String = "العلاجات"
    override val onPhoneOnly: String = "مخزّنة على هذا الهاتف فقط، وليست ضمن أي نسخة احتياطية سحابية."
    override val onPhoneAndItsBackups: String =
        "مخزّنة على هذا الـ${isolate("iPhone")}. تشملها نسختك الاحتياطية على ${isolate("iCloud")} أو الكمبيوتر إن كنت تستخدمها."
    override val onComputerAndItsBackups: String =
        "مخزّنة على هذا الكمبيوتر. قد تشملها النسخة الاحتياطية للكمبيوتر إن كنت تستخدمها."
    override val export: String = "تصدير كل شيء"
    override val exportFormat: String =
        "التصدير ملف ${isolate("ZIP")} واحد فيه ملف ${isolate("JSON")} ومجموعة ملفات ${isolate("CSV")}."
    override val exportNotAvailable: String = "حفظ التصدير غير متاح على هذا الجهاز."
    override val exportFailed: String = "لم يكتمل التصدير."
    override val exportFailedToast: String = "لم يكتمل التصدير"
    override val exportSaved: String = "حُفظ التصدير"
    override val didNotLoad: String = "تعذّر تحميل البيانات المخزّنة"
    override val didNotUpdate: String = "تعذّر تحديث الأعداد"

    override fun exporting(done: Int, total: Int): String {
        val progress = "جارٍ تصدير ${groupedNumber(done)} من ${groupedNumber(total)}"
        return ArabicPlural(
            zero = "$progress سجل",
            one = "$progress سجل",
            two = "$progress سجلين",
            few = "$progress سجلات",
            many = "$progress سجلًا",
            other = "$progress سجل",
        ).forCount(total)
    }
}

/** [SettingsStrings.Logs] in Arabic. A banner's line is drawn left to right, so its two sit in an isolate. */
private object ArabicLogs : SettingsStrings.Logs {
    override val title: String = "السجلات والبلاغات"
    override val rowOn: String = "مفعّل"
    override val rowOff: String = "متوقف"
    override val keepLog: String = "الاحتفاظ بسجل على الجهاز"
    override val keepLogOn: String = "يبقى على هذا الجهاز، مع إزالة التفاصيل الشخصية."
    override val keepLogOff: String = "متوقف: لا يُكتب شيء."
    override val didNotSave: String = "تعذّر حفظ إعداد السجل"
    override val reportProblem: String = "الإبلاغ عن مشكلة"
    override val reportProblemLine: String = "اطّلع على البلاغ قبل إرساله."
    override val deleteLog: String = "حذف السجل"
    override val deleteLogLine: String = "يزيل السجل المحفوظ على هذا الجهاز."
    override val deleteTitle: String = "حذف السجل؟"
    override val deleteBody: String = "لا يمكن التراجع عن هذا."
    override val cancel: String = "إلغاء"
    override val logDeleted: String = "حُذف السجل"
    override val logNotDeleted: String = "تعذّر حذف السجل"
    override val footer: String = "لا يرسل ${isolate("Flaremap")} شيئًا من تلقاء نفسه."
    override val previewLine: String = "هذا كل ما ستتم مشاركته. أنت من يرسله."
    override val to: String = "إلى"
    override val subject: String = "الموضوع"
    override val message: String = "الرسالة"
    override val attachedFile: String = "الملف المرفق"
    override val opensMail: String = "يفتح تطبيق البريد مع إرفاق هذا البلاغ."
    override val savesThenMail: String = "يحفظ البلاغ ثم يفتح تطبيق البريد."
    override val openEmail: String = "فتح البريد"
    override val empty: String = "لا يوجد سجل لمشاركته بعد."
    override val unreadable: String = "تعذّرت قراءة السجل"
    override val reportNotSaved: String = "تعذّر حفظ البلاغ"
    override val noMailApp: String = "لم يُعثر على تطبيق بريد"
    override val noMailAppPhone: String = isolate("انسخ العنوان، أو شارك البلاغ بطريقة أخرى.")
    override val noMailAppDesktop: String = isolate("حُفظ البلاغ. أرفقه برسالة إلى العنوان أعلاه.")
    override val copyAddress: String = "نسخ العنوان"
    override val shareReport: String = "مشاركة البلاغ"
    override val dismiss: String = "إخفاء"
    override val addressCopied: String = "تم نسخ العنوان"
    override val copyFailed: String = "تعذّر النسخ"
}
