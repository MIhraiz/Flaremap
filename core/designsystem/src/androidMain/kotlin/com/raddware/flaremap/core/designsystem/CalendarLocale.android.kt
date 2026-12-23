package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.CalendarLocale
import java.util.Locale

internal actual fun calendarLocale(languageTag: String): CalendarLocale = Locale.forLanguageTag(languageTag)
