package com.raddware.flaremap.feature.today.impl

import com.raddware.flaremap.core.localization.isolate

/** [TodayStrings] in English. */
internal object EnglishTodayStrings : TodayStrings {
    override val title: String = "Today"

    override fun switchPerson(name: String): String = "Switch person, ${isolate(name)}"

    override val settings: String = "Settings"
    override val didNotLoad: String = "Couldn't load person"
    override val tryAgain: String = "Try again"
    override val sampleName: String = "Sam"
}
