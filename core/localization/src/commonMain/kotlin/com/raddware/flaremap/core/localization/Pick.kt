package com.raddware.flaremap.core.localization

/**
 * The value for this language. Every language is a required argument, so a new language breaks every call until its
 * value exists (L10N-02).
 */
public fun <T> AppLanguage.pick(english: T, arabic: T): T = when (this) {
    AppLanguage.English -> english
    AppLanguage.Arabic -> arabic
}
