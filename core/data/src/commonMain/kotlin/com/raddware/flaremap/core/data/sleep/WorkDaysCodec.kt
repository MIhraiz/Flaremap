package com.raddware.flaremap.core.data.sleep

/** The `person_setting` key and text form of the work days: the ISO numbers of the weekdays, such as `1,2,3,4,5`. */
internal object WorkDaysCodec {
    const val KEY: String = "work_days"

    fun encode(workDays: Set<Weekday>): String = workDays.map { it.isoNumber }.sorted().joinToString(",")

    /** The weekdays in [stored], or `null` when it holds anything else (a newer or broken build). */
    fun decode(stored: String): Set<Weekday>? {
        val days = if (stored.isEmpty()) emptyList() else stored.split(",").map { token -> days(token) }
        return if (days.any { it == null }) null else days.filterNotNull().toSet()
    }

    private fun days(token: String): Weekday? = Weekday.entries.firstOrNull { it.isoNumber.toString() == token }
}
