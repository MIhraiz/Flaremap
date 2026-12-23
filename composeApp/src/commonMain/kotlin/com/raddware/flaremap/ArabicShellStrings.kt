package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.localization.ArabicPlural
import com.raddware.flaremap.core.localization.isolate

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
    override val startError: ShellStrings.StartError = ArabicStartError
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

/** The app's name, kept apart from the Arabic around it. */
private val app = isolate("Flaremap")

/** That the app sent nothing, which each cause says. */
private const val NOTHING_SENT = "لم يُرسَل أي شيء إلى أي مكان."

/**
 * The start error in Arabic: a machine draft, reviewed by nobody (`UNVERIFIED.md`). The draft page has some of these
 * words; the others follow its English.
 */
internal object ArabicStartError : ShellStrings.StartError {
    override val tryingAgain: String = "جارٍ المحاولة"
    override val saveCopy: String = "حفظ نسخة"
    override val saving: String = "جارٍ الحفظ"
    override val updateApp: String = "تحديث التطبيق"
    override val startFreshLabel: String = "البدء من جديد"
    override val startFreshHint: String = "يحذف كل ما هو مخزّن على هذا الجهاز"
    override val copySaved: String = "حُفظت النسخة"
    override val copyNotWritten: String = "تعذّر حفظ النسخة"
    override val copyNotWrittenLine: String = "لا يمكن الكتابة في المكان الذي اخترته. اختر مكانًا آخر."
    override val copyNotRead: String = "تعذّرت قراءة ملف البيانات"
    override val copyNotReadLine: String = "قد يكون تالفًا أو مفقودًا، لذلك لم تُحفظ أي نسخة."
    override val unlockNotConfirmed: String = "تعذّر التأكد من هويتك"
    override val unlockNotConfirmedLine: String = "افتح قفل جهازك للمتابعة."
    override val updateNotBuilt: String = "غير متاح بعد"
    override val updateNotBuiltLine: String = "التحديث من هنا غير متاح بعد."
    override val dismiss: String = "إخفاء"
    override val startFresh: ShellStrings.StartFresh = ArabicStartFresh
    override val report: ShellStrings.ProblemEmail = ArabicProblemEmail

    override fun words(cause: StorageCause): StartErrorWords = when (cause) {
        StorageCause.Damaged -> StartErrorWords(
            title = "ملف بياناتك تالف",
            what = "تعذّر على $app قراءة البيانات على هذا الجهاز. $NOTHING_SENT",
            advice = "احفظ نسخة ثم أبلغ عن المشكلة. البدء من جديد هو الحل الأخير.",
        )

        StorageCause.NewerVersion -> StartErrorWords(
            title = "بياناتك تحتاج إلى إصدار أحدث",
            what = "حُفظت بإصدار من $app أحدث من هذا الإصدار. $NOTHING_SENT",
            advice = "حدّث التطبيق لفتحها.",
        )

        StorageCause.NoSpace -> StartErrorWords(
            title = "لا توجد مساحة كافية",
            what = "يحتاج $app إلى مساحة خالية على هذا الجهاز لفتح بياناتك. $NOTHING_SENT",
            advice = "أخلِ بعض المساحة ثم حاول مجددًا.",
        )

        StorageCause.InUse -> StartErrorWords(
            title = "بياناتك قيد الاستخدام",
            what = "يستخدم برنامج آخر بيانات $app. $NOTHING_SENT",
            advice = "أغلقه ثم حاول مجددًا.",
        )

        // The words of the question after such a delete, which are true here too (S1193).
        StorageCause.ResetPending -> with(ArabicStartFresh) {
            StartErrorWords(title = unfinishedTitle, what = unfinishedText, advice = deleteBrokeLine)
        }

        // For a library that does not load these are the nearest words of the draft, not its own (S1111, S1185).
        StorageCause.NotKnown, StorageCause.LibraryNotLoaded -> StartErrorWords(
            title = "تعذّر تحميل بياناتك",
            what = "تعذّر على $app فتح البيانات المخزّنة على هذا الجهاز. $NOTHING_SENT",
            advice = "حاول مجددًا. وإن استمر الخطأ فاحفظ نسخة وأبلغ عن المشكلة.",
        )
    }

    override fun copySavedLine(name: String): String = "${isolate(name)}. تحتوي على بياناتك، فأبقِها خاصة."
}

/** The question "Start fresh?" in Arabic: a machine draft, as [ArabicStartError] is. */
internal object ArabicStartFresh : ShellStrings.StartFresh {
    override val title: String = "البدء من جديد؟"
    override val text: String =
        "سيحذف هذا كل ما يخزّنه $app على هذا الجهاز: الأشخاص والأمراض والإدخالات والإعدادات. " +
            "لا يمكن التراجع عن ذلك. الملفات التي حفظتها أو صدّرتها لا تُحذف."
    override val saveCopyFirst: String = "احفظ نسخة أولًا حتى لا يضيع ملف البيانات."
    override val copyWasSaved: String = "حُفظت نسخة. ما زال بإمكانك الإلغاء."
    override val copyWasSavedBefore: String = "حُفظت نسخة."
    override val understood: String = "أفهم أن كل شيء سيُحذف"
    override val cancel: String = "إلغاء"
    override val deleteEverything: String = "احذف كل شيء"
    override val deleting: String = "جارٍ الحذف"
    override val nothingDeleted: String = "لم يُحذف أي شيء"
    override val nothingDeletedLine: String = "بياناتك كما كانت."
    override val deleteBroke: String = "تعذّر حذف كل شيء"
    override val deleteBrokeLine: String = "قد يبقى بعض بياناتك على هذا الجهاز. حاول مجددًا."
    override val unfinishedTitle: String = "تعذّر إكمال الحذف"
    override val unfinishedText: String =
        "سيُكمل $app الحذف تلقائيًا، الآن أو عند فتحه في المرة القادمة."
    override val close: String = "إغلاق"
}

/** "Report a problem" in Arabic: a machine draft, as [ArabicStartError] is. */
internal object ArabicProblemEmail : ShellStrings.ProblemEmail {
    override val title: String = "الإبلاغ عن مشكلة"
    override val text: String =
        "يفتح هذا تطبيق البريد مع الرسالة أدناه. لا يُرسَل أي شيء حتى ترسله أنت."
    override val to: String = "إلى"
    override val subject: String = "الموضوع"
    override val message: String = "الرسالة"
    override val isMasked: String =
        "لا تتضمن بيانات صحية ولا ملاحظات. الأرقام وعناوين البريد والمسارات مخفية."
    override val openEmail: String = "فتح البريد"
    override val copy: String = "نسخ"
    override val copied: String = "تم النسخ"
    override val copyFailed: String = "تعذّر النسخ"
    override val close: String = "إغلاق"

    override fun noMailApp(address: String): String =
        "لم يُعثر على تطبيق بريد. انسخ الرسالة وأرسلها إلى ${isolate(address)}."
}
