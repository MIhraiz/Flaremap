package com.raddware.flaremap.core.common

/**
 * The device's time zone, as an id such as `Europe/London`; injected, so a screen that works out "today" with the
 * clock is deterministic in tests (KT-05, KT-07).
 */
public fun interface TimeZoneSource {
    /** The zone the device is in now; it may differ between calls when the user travels. */
    public fun zoneId(): String
}
