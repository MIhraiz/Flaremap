package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.TimeZoneSource

/** A [TimeZoneSource] for tests: the device is in [zone] until the test moves it. */
public class FakeTimeZoneSource(public var zone: String = "UTC") : TimeZoneSource {
    override fun zoneId(): String = zone
}
