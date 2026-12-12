package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The app language as a test sets it, with no setting behind it. */
internal class TestLanguageSource(initial: AppLanguage = AppLanguage.English) : LanguageSource {
    private val current = MutableStateFlow(initial)
    override val language: StateFlow<AppLanguage> = current

    fun change(to: AppLanguage) {
        current.value = to
    }
}
