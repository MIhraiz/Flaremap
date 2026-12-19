package com.raddware.flaremap.feature.today.impl.today

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.feature.today.impl.todayStrings

/** The texts of Today's toast, resolved when the toast is drawn (ADR 0011 amendment, L10N-05). */
internal enum class TodayMessage : LocalizedText {
    DidNotLoad,
    TryAgain,
    ;

    override fun resolve(language: AppLanguage): String = when (this) {
        DidNotLoad -> todayStrings(language).didNotLoad
        TryAgain -> todayStrings(language).tryAgain
    }
}
