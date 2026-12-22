package com.raddware.flaremap

import com.raddware.flaremap.core.localization.RegionWeek
import org.koin.core.annotation.Single
import platform.Foundation.NSCalendar

/** Found by the common scan. The user's current calendar, which numbers Sunday 1, as [RegionWeek] does. */
@Single
internal class IosRegionWeek : RegionWeek {
    override fun firstDay(): Int = NSCalendar.currentCalendar.firstWeekday.toInt()
}
