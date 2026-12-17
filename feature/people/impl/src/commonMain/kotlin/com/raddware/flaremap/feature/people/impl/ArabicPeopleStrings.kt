package com.raddware.flaremap.feature.people.impl

import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.localization.isolate
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
/** [PeopleStrings] in Arabic, a machine draft for the owner's review (`docs/UNVERIFIED.md`). */
internal object ArabicPeopleStrings : PeopleStrings, PeopleStrings.Samples {
    override val title: String = "الأشخاص"
    override val back: String = "رجوع"
    override val addPerson: String = "إضافة شخص"
    override val didNotLoad: String = "تعذّر تحميل الأشخاص"
    override val tryAgain: String = "حاول مرة أخرى"
    override val didNotUpdate: String = "لم تُحدَّث قائمة الأشخاص"
    override val loggedToday: String = "سُجِّل اليوم"
    override val notYetToday: String = "لم يُسجَّل اليوم بعد"
    override val switchFailed: String = "تعذّر تبديل الشخص"
    override val todayDidNotLoad: String = "لم تُحمَّل إدخالات اليوم"
    override val personDidNotLoad: String = "تعذّر تحميل الشخص"
    override val personRemoved: String = "أُزيل هذا الشخص"
    override val newPersonTitle: String = "إضافة شخص"
    override val editPersonTitle: String = "تعديل الشخص"
    override val whoIsThisLabel: String = "من هذا؟"

    override fun relationName(relation: Relation): String = when (relation) {
        Relation.Me -> "أنا"
        Relation.CaredFor -> "شخص أرعاه"
    }

    override val dismiss: String = "إغلاق"
    override val close: String = "إغلاق"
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

    override val save: String = "حفظ"
    override val deletePerson: String = "حذف الشخص"
    override val lastPersonReason: String = "يحتاج التطبيق إلى شخص واحد على الأقل."
    override val saveFailed: String = "تعذّر الحفظ، لكن تغييراتك ما زالت هنا."
    override val nameMissing: String = "أدخل اسمًا."
    override val hiddenMe: String = "أظهِر هذا الشخص أولًا لتجعله «أنا»."
    override val deleteFailed: String = "تعذّر حذف هذا الشخص."

    override fun deleteTitle(name: String): String = "حذف ${isolate(name)} وكل بياناته؟"

    override fun deleteBody(name: String): String =
        "سيُزال كل ما يخص ${isolate(name)} من أمراض وسجلات وصور من هذا الجهاز. لا يمكن التراجع عن ذلك."

    override val cancel: String = "إلغاء"
    override val delete: String = "حذف"
    override val discardTitle: String = "تجاهل التغييرات؟"
    override val discardBody: String = "لن تُحفظ تغييراتك على هذا الشخص."
    override val keepEditing: String = "متابعة التحرير"
    override val discard: String = "تجاهل"

    override val replaceMeTitle: String = "تغيير من هو «أنا»؟"

    override fun replaceMeBody(name: String): String =
        "سيصبح ${isolate(name)} «شخصًا أرعاه»، لأن شخصًا واحدًا فقط يمكن أن يكون «أنا»."

    override val replaceMe: String = "تغيير"

    override val samples: PeopleStrings.Samples = this
    override val firstName: String = "سام"
    override val secondName: String = "نور"
    override val thirdName: String = "رامي"
}
