package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.CalendarLocale
import androidx.compose.ui.text.intl.Locale
import com.raddware.flaremap.core.localization.AppLanguage

/** The first day of the week the user set on the device, as the tag's own keyword ("en-US-u-fw-mon"). */
private val FirstDayKeyword = Regex("-u-(?:.*-)?(fw-[a-z]{3})(?:-|$)")

/**
 * The language tag of Material's calendar (UI-03; `SPEC.md` J4): the app's [language] for the weekday letters, the
 * [device]'s region and its own choice of a first day for the start of the week, and Western digits.
 */
internal fun calendarLanguageTag(language: AppLanguage, device: Locale): String {
    val region = device.region.ifEmpty { null }
    val firstDay = FirstDayKeyword.find(device.toLanguageTag())?.groupValues?.last()
    return listOfNotNull(language.tag, region, "u", firstDay, "nu-latn").joinToString("-")
}

/** Material's locale for [languageTag]; its type is the platform's own, and common code cannot make one. */
internal expect fun calendarLocale(languageTag: String): CalendarLocale
