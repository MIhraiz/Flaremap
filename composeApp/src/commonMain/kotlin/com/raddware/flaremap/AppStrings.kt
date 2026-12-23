package com.raddware.flaremap

import com.raddware.flaremap.core.data.DataStrings
import com.raddware.flaremap.core.data.dataStrings
import com.raddware.flaremap.core.designsystem.DesignSystemStrings
import com.raddware.flaremap.core.designsystem.designSystemStrings
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick
import com.raddware.flaremap.core.toast.ToastStrings
import com.raddware.flaremap.core.toast.toastStrings
import com.raddware.flaremap.core.ui.UiStrings
import com.raddware.flaremap.core.ui.uiStrings
import com.raddware.flaremap.feature.checkin.impl.CheckInStrings
import com.raddware.flaremap.feature.checkin.impl.checkInStrings
import com.raddware.flaremap.feature.illnesses.impl.IllnessesStrings
import com.raddware.flaremap.feature.illnesses.impl.illnessesStrings
import com.raddware.flaremap.feature.onboarding.impl.OnboardingStrings
import com.raddware.flaremap.feature.onboarding.impl.onboardingStrings
import com.raddware.flaremap.feature.people.impl.PeopleStrings
import com.raddware.flaremap.feature.people.impl.peopleStrings
import com.raddware.flaremap.feature.settings.impl.SettingsStrings
import com.raddware.flaremap.feature.settings.impl.settingsStrings
import com.raddware.flaremap.feature.today.impl.TodayStrings
import com.raddware.flaremap.feature.today.impl.todayStrings
import com.raddware.flaremap.feature.treatments.impl.TreatmentsStrings
import com.raddware.flaremap.feature.treatments.impl.treatmentsStrings

/**
 * Every module's texts, one property per module's strings (ADR 0012, L10N-02): the complete index, and the entry for
 * text the app's own code builds. The constructor has no defaults, so a module left out does not compile, and an
 * architecture test fails when a strings interface is not one of its properties. A data class: it only holds one
 * value per module, so its constructor grows with the modules, which detekt's `LongParameterList` allows a data class
 * (`ignoreDataClasses`, its default; S355).
 */
internal data class AppStrings(
    val checkIn: CheckInStrings,
    val data: DataStrings,
    val designSystem: DesignSystemStrings,
    val illnesses: IllnessesStrings,
    val onboarding: OnboardingStrings,
    val people: PeopleStrings,
    val settings: SettingsStrings,
    val shell: ShellStrings,
    val toast: ToastStrings,
    val today: TodayStrings,
    val treatments: TreatmentsStrings,
    val ui: UiStrings,
)

/** The app's texts in English. */
internal val EnglishAppStrings: AppStrings = appStringsOf(AppLanguage.English)

/** The app's texts in Arabic. */
internal val ArabicAppStrings: AppStrings = appStringsOf(AppLanguage.Arabic)

/** The app's texts in [language]. */
internal fun appStrings(language: AppLanguage): AppStrings =
    language.pick(english = EnglishAppStrings, arabic = ArabicAppStrings)

private fun appStringsOf(language: AppLanguage): AppStrings = AppStrings(
    checkIn = checkInStrings(language),
    data = dataStrings(language),
    designSystem = designSystemStrings(language),
    illnesses = illnessesStrings(language),
    onboarding = onboardingStrings(language),
    people = peopleStrings(language),
    settings = settingsStrings(language),
    shell = shellStrings(language),
    toast = toastStrings(language),
    today = todayStrings(language),
    treatments = treatmentsStrings(language),
    ui = uiStrings(language),
)
