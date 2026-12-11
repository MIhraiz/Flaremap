package com.raddware.flaremap.core.localization

import kotlinx.coroutines.flow.StateFlow

/** The app language for text built outside composition, such as notifications and exported files (ADR 0012). */
public interface LanguageSource {
    public val language: StateFlow<AppLanguage>
}
