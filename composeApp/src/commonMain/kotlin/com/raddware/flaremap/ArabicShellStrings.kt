package com.raddware.flaremap

import com.raddware.flaremap.core.localization.ArabicPlural

/** [ShellStrings] in Arabic, with its crash part. */
internal object ArabicShellStrings : ShellStrings, ShellStrings.Crash {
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
    override val crash: ShellStrings.Crash = this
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
