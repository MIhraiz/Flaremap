package com.raddware.flaremap.core.common

import kotlinx.datetime.TimeZone
import org.koin.core.annotation.Single

/** The zone the system reports at each call, so a change of zone is seen at the next read. */
@Single
internal class SystemTimeZoneSource : TimeZoneSource {
    override fun zoneId(): String = TimeZone.currentSystemDefault().id
}
