package com.raddware.flaremap.feature.illnesses.impl.list

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.feature.illnesses.impl.illnessesStrings

/** The texts of the list's toasts, resolved when the toast is drawn (ADR 0011 amendment, L10N-05). */
internal enum class IllnessesMessage : LocalizedText {
    DidNotUpdate,
    TryAgain,
    IllnessRemoved,
    Reload,
    ;

    override fun resolve(language: AppLanguage): String = when (this) {
        DidNotUpdate -> illnessesStrings(language).didNotUpdate
        TryAgain -> illnessesStrings(language).tryAgain
        IllnessRemoved -> illnessesStrings(language).illnessRemoved
        Reload -> illnessesStrings(language).reload
    }
}
