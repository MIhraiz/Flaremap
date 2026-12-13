package com.raddware.flaremap.feature.people.impl

/** [PeopleStrings] in Arabic, a machine draft for the owner's review (`docs/UNVERIFIED.md`). */
internal object ArabicPeopleStrings : PeopleStrings, PeopleStrings.Samples {
    override val title: String = "الأشخاص"
    override val back: String = "رجوع"
    override val addPerson: String = "إضافة شخص"
    override val didNotLoad: String = "تعذّر تحميل الأشخاص"
    override val tryAgain: String = "حاول مرة أخرى"
    override val didNotUpdate: String = "لم تُحدَّث قائمة الأشخاص"
    override val personDidNotLoad: String = "تعذّر تحميل الشخص"
    override val personRemoved: String = "أُزيل هذا الشخص"
    override val samples: PeopleStrings.Samples = this
    override val firstName: String = "سام"
    override val secondName: String = "نور"
    override val thirdName: String = "رامي"
}
