package com.raddware.flaremap.feature.onboarding.impl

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

    override fun count(step: Int, of: Int): String = "$step من $of"

    override fun spokenCount(step: Int, of: Int): String = "الخطوة $step من $of"
}
