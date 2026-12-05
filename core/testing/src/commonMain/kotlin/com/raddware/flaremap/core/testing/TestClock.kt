package com.raddware.flaremap.core.testing

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** A [Clock] for tests that stands still at [now] until the test moves it (KT-05, KT-07). */
public class TestClock(public var now: Instant = Instant.fromEpochMilliseconds(0)) : Clock {
    override fun now(): Instant = now

    /** Moves the clock forward by [duration]. */
    public fun advanceBy(duration: Duration) {
        now += duration
    }
}
