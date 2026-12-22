package com.raddware.flaremap

import com.raddware.flaremap.core.localization.RegionWeek
import org.koin.core.annotation.Single
import java.util.Calendar

/**
 * Found by the common scan. The JVM's default locale's calendar, taken from the operating system at start, which
 * numbers Sunday 1, as [RegionWeek] does.
 */
@Single
internal class DesktopRegionWeek : RegionWeek {
    override fun firstDay(): Int = Calendar.getInstance().firstDayOfWeek
}
