package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.data.sleep.Nap
import com.raddware.flaremap.core.data.sleep.Night
import com.raddware.flaremap.core.data.sleep.Weekday
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The nights, naps and work days that [FakeSleepRepository] and [FakeWorkDaysRepository] share, so the label a night
 * takes comes from the work days set through the other. Set [failure] to make every call of both fail with it; a flow
 * collected while it is set emits it once and completes.
 */
public class FakeSleepData {
    internal val nightState = MutableStateFlow<List<Night>>(emptyList())
    internal val napState = MutableStateFlow<List<Nap>>(emptyList())
    internal val workDayState = MutableStateFlow<Map<String, Set<Weekday>>>(emptyMap())

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    /** The nights stored now, in the order they were made. */
    public val nights: List<Night> get() = nightState.value

    /** The naps stored now, in the order they were made. */
    public val naps: List<Nap> get() = napState.value
}
