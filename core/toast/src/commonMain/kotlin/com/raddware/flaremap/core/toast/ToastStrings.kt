package com.raddware.flaremap.core.toast

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/**
 * The texts of `core:toast`: its own action and close button, and the kinds a screen reader says before the message
 * (toast design 17, HANDOFF sections 2.1 and 5; ADR 0012, L10N-02). A toast's message and its sender's action come
 * from the sender, as [com.raddware.flaremap.core.localization.LocalizedText].
 */
public interface ToastStrings {
    /** The Undo kind's action. */
    public val undo: String

    /** The close button's spoken name. */
    public val dismiss: String

    /** Said before a Warning's message. */
    public val attention: String

    /** Said before an Error's message. */
    public val problem: String

    /** Said before an Offline toast's message. */
    public val offline: String
}

/** This module's texts in [language]. */
public fun toastStrings(language: AppLanguage): ToastStrings =
    language.pick(english = EnglishToastStrings, arabic = ArabicToastStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentToastStrings(): ToastStrings = toastStrings(LocalAppLanguage.current)
