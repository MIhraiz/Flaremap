package com.raddware.flaremap.core.toast

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.core.localization.pick

/** A sender's text in the tests: a data class, as L10N-05 asks of every sender, so equal texts are equal. */
internal data class TestText(val english: String, val arabic: String) : LocalizedText {
    override fun resolve(language: AppLanguage): String = language.pick(english = english, arabic = arabic)
}
