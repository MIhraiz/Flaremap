package com.raddware.flaremap.core.data.reminders

import com.raddware.flaremap.core.data.treatments.TreatmentRules

/** The rule every [EveningTimeRepository] applies, in one place so the Room implementation and the fake agree. */
public object EveningTimeRules {
    /** Whether [minuteOfDay] is a minute of the day, 00:00 to 23:59, or `null` for no reminder. */
    public fun isValid(minuteOfDay: Int?): Boolean =
        minuteOfDay == null || minuteOfDay in 0 until TreatmentRules.MINUTES_PER_DAY
}
