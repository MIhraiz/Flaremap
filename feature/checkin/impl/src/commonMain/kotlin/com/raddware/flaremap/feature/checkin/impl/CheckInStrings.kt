package com.raddware.flaremap.feature.checkin.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/** The texts of `feature:checkin` (ADR 0012, L10N-02). */
public interface CheckInStrings {
    /** The check-in's own failure: nothing could be shown. */
    public val didNotLoad: String

    public val tryAgain: String

    /** The check-in's own failure: its person was deleted while it was open. */
    public val personRemoved: String

    public val close: String
}

/** This module's texts in [language]. */
public fun checkInStrings(language: AppLanguage): CheckInStrings =
    language.pick(english = EnglishCheckInStrings, arabic = ArabicCheckInStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentCheckInStrings(): CheckInStrings = checkInStrings(LocalAppLanguage.current)
