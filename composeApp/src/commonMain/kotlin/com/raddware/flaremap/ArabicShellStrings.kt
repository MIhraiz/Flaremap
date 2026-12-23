package com.raddware.flaremap

import com.raddware.flaremap.core.localization.ArabicPlural
import com.raddware.flaremap.core.localization.isolate

/** [ShellStrings] in Arabic, with its start error and crash parts. */
internal object ArabicShellStrings : ShellStrings, ShellStrings.StartError, ShellStrings.Crash {
    override val appName: String = "Flaremap"
    override val navToday: String = "اليوم"
    override val navIllnesses: String = "الأمراض"
    override val navInsights: String = "الرؤى"
    override val quickLog: String = "تسجيل سريع"
    override val quickLogShort: String = "سجّل"
    override val exitHint: String = "اضغط رجوع مرة أخرى للخروج"
    override val discardTitle: String = "تجاهل التغييرات؟"
    override val discardBody: String = "سيضيع كل ما لم تحفظه."
    override val keepEditing: String = "متابعة التحرير"
    override val discard: String = "تجاهل"
    override val closeQuestion: String = "إغلاق"
    override val startDidNotLoad: String = "تعذّر تحميل بياناتك"
    override val startError: ShellStrings.StartError = this
    override val saveCopy: String = "حفظ نسخة"
    override val deleteEverything: String = "احذف كل شيء"
    override val crash: ShellStrings.Crash = this
    override val crashOffer: ShellStrings.CrashOffer = ArabicCrashOffer
    override val crashRecordNotDeleted: String = "لم يُحذف سجل العطل. سيُعرض مرة أخرى عند التشغيل التالي."
    override val bannerTitle: String = "حدث عطل"
    override val details: String = "التفاصيل"
    override val dismiss: String = "إخفاء"
    override val recordTitle: String = "سجل العطل"
    override val recordTitleSeveral: String = "سجلات الأعطال"
    override val close: String = "إغلاق"
    override val trace: String = "تتبّع المكدّس"
    override val copy: String = "نسخ"
    override val copied: String = "تم النسخ"
    override val copyFailed: String = "تعذّر النسخ"

    override fun crashCount(count: Int): String = ArabicPlural(
        zero = "$count عطل",
        one = "عطل واحد",
        two = "عطلان",
        few = "$count أعطال",
        many = "$count عطلًا",
        other = "$count عطل",
    ).forCount(count)

    override fun repeated(count: Int): String = ArabicPlural(
        zero = "تكرر $count مرة",
        one = "تكرر مرة واحدة",
        two = "تكرر مرتين",
        few = "تكرر $count مرات",
        many = "تكرر $count مرة",
        other = "تكرر $count مرة",
    ).forCount(count)
}

/** The crash offer in Arabic: a machine draft, reviewed by nobody (`UNVERIFIED.md`). */
internal object ArabicCrashOffer : ShellStrings.CrashOffer {
    override val title: String = "أُغلق ${isolate("Flaremap")} بشكل غير متوقع"
    override val bodyPhone: String =
        "حُفظ سجل للمشكلة على هذا الهاتف: يمكنك قراءته قبل إرسال أي شيء، و«تجاهل» يحذفه."
    override val bodyDesktop: String =
        "حُفظ سجل للمشكلة على هذا الجهاز: يمكنك قراءته قبل إرسال أي شيء، و«تجاهل» يحذفه."
    override val viewReport: String = "عرض التقرير"
    override val dismiss: String = "تجاهل"
    override val close: String = "إغلاق"
}
