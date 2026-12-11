package com.raddware.flaremap.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/** The texts of `core:ui`: the default slots of the screen-state layout (ADR 0012, L10N-02). */
public interface UiStrings {
    /** Spoken name of the loading indicator. */
    public val loading: String

    /** The default empty line; calm, with no guilt (UI-14). */
    public val empty: String

    /** A failure with no wording of its own (UI-16). */
    public val unexpectedError: String

    /** No connection. */
    public val offlineError: String

    /** The default error slot's action. */
    public val retry: String
}

/** This module's texts in [language]. */
public fun uiStrings(language: AppLanguage): UiStrings =
    language.pick(english = EnglishUiStrings, arabic = ArabicUiStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentUiStrings(): UiStrings = uiStrings(LocalAppLanguage.current)
