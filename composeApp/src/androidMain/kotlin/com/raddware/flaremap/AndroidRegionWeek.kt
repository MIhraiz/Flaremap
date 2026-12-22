package com.raddware.flaremap

import com.raddware.flaremap.core.localization.RegionWeek
import org.koin.core.annotation.Single
import java.util.Calendar

/** Found by the common scan. The default locale's calendar, which numbers Sunday 1, as [RegionWeek] does. */
@Single
internal class AndroidRegionWeek : RegionWeek {
    override fun firstDay(): Int = Calendar.getInstance().firstDayOfWeek
}
