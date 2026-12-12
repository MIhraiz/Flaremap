package com.raddware.flaremap.feature.illnesses.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/** The texts of `feature:illnesses` (ADR 0012, L10N-02). */
public interface IllnessesStrings {
    /** The list's own failure: nothing could be shown. */
    public val didNotLoad: String

    /** The failure's action: loads again. */
    public val tryAgain: String
}

/** This module's texts in [language]. */
public fun illnessesStrings(language: AppLanguage): IllnessesStrings =
    language.pick(english = EnglishIllnessesStrings, arabic = ArabicIllnessesStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentIllnessesStrings(): IllnessesStrings = illnessesStrings(LocalAppLanguage.current)
