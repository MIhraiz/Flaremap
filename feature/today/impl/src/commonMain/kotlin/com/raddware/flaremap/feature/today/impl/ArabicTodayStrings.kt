package com.raddware.flaremap.feature.today.impl

import com.raddware.flaremap.core.localization.isolate

/** [TodayStrings] in Arabic, a machine draft for the owner's review (`docs/UNVERIFIED.md`). */
internal object ArabicTodayStrings : TodayStrings {
    override val title: String = "اليوم"

    override fun switchPerson(name: String): String = "تبديل الشخص، ${isolate(name)}"

    override val settings: String = "الإعدادات"
    override val didNotLoad: String = "تعذّر تحميل الشخص"
    override val tryAgain: String = "حاول مرة أخرى"
    override val sampleName: String = "سام"
}
