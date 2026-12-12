package com.raddware.flaremap.feature.people.impl.list

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.feature.people.impl.peopleStrings

/** The texts of the list's toasts, resolved when the toast is drawn (ADR 0011 amendment, L10N-05). */
internal enum class PeopleListMessage : LocalizedText {
    DidNotUpdate,
    TryAgain,
    ;

    override fun resolve(language: AppLanguage): String = when (this) {
        DidNotUpdate -> peopleStrings(language).didNotUpdate
        TryAgain -> peopleStrings(language).tryAgain
    }
}
