package com.raddware.flaremap

import com.raddware.flaremap.core.localization.LanguageSource
import org.koin.mp.KoinPlatform

/**
 * The desktop window's title: the app's name from the app's strings in the app language (ADR 0012). The window is
 * built before the root, so it reads the language once, from the source the root follows; the name is the same in
 * every language (Q8).
 */
public fun appWindowTitle(): String =
    appStrings(KoinPlatform.getKoin().get<LanguageSource>().language.value).shell.appName
