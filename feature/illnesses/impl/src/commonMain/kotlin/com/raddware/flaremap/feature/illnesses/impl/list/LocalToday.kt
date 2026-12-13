package com.raddware.flaremap.feature.illnesses.impl.list

import com.raddware.flaremap.core.common.TimeZoneSource
import com.raddware.flaremap.core.data.checkin.CheckInRules
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/** Where the Illnesses list learns which local day it is. */
internal interface LocalToday {
    /**
     * Today as days since 1970-01-01 in the device's zone, then again each time that changes: at local midnight, and
     * when the device's zone changes to one where it is another day (owner, 2026-12-13). `null` for a zone that does
     * not exist, which the system never gives.
     */
    fun days(): Flow<Long?>
}

/**
 * Today from [clock] in the zone [zones] gives, read again every minute ([CheckEvery]): a time-zone change has no
 * signal the common code can hear, so the day is looked at on a coarse beat instead, which also catches a device
 * waking from sleep after midnight (S460). Runs only while the list's Store collects it.
 */
@Single
internal class DeviceLocalToday(private val clock: Clock, private val zones: TimeZoneSource) : LocalToday {
    override fun days(): Flow<Long?> = flow {
        while (true) {
            emit(CheckInRules.localDay(clock.now(), zones.zoneId()))
            delay(CheckEvery)
        }
    }.distinctUntilChanged()
}

/** How often [DeviceLocalToday] looks at the day again (S460). */
internal val CheckEvery = 1.minutes
