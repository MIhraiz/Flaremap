package com.raddware.flaremap.core.localization

/**
 * Text chosen now and read later, in the language of the moment it is shown (a toast, a notification). Implemented by
 * an object, an enum entry or a data class, never a lambda, so two equal messages are equal (L10N-05).
 */
public interface LocalizedText {
    public fun resolve(language: AppLanguage): String
}
