package com.raddware.flaremap.feature.illnesses.impl.templates

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.feature.illnesses.impl.illnessesStrings

/** The texts of the templates screen's toast, resolved when the toast is drawn (ADR 0011 amendment, L10N-05). */
internal enum class TemplatesMessage : LocalizedText {
    DidNotUpdate,
    TryAgain,
    ;

    override fun resolve(language: AppLanguage): String = when (this) {
        DidNotUpdate -> illnessesStrings(language).templatesDidNotUpdate
        TryAgain -> illnessesStrings(language).tryAgain
    }
}
