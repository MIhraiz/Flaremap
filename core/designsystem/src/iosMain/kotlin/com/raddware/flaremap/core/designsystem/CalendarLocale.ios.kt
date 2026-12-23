package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.CalendarLocale
import platform.Foundation.NSLocale

internal actual fun calendarLocale(languageTag: String): CalendarLocale = NSLocale(localeIdentifier = languageTag)
