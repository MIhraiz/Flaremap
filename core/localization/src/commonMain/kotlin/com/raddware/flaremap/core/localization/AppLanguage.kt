package com.raddware.flaremap.core.localization

/**
 * A language the app has text for (ADR 0012).
 *
 * @property tag the language's BCP 47 tag.
 * @property isRightToLeft whether the language is written right to left, which sets the layout direction.
 * @property ownName the language's own name in its own script, shown the same in every app language. It is the one
 * text that lives outside a strings object (L10N-01, L10N-03).
 */
public enum class AppLanguage(public val tag: String, public val isRightToLeft: Boolean, public val ownName: String) {
    English(tag = "en", isRightToLeft = false, ownName = "English"),
    Arabic(tag = "ar", isRightToLeft = true, ownName = "العربية"),
}
