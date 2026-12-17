package com.raddware.flaremap.feature.settings.impl.trackers

import com.raddware.flaremap.core.data.dataStrings
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.feature.settings.impl.settingsStrings

/** The toast text of a switch that did not save: "Stress did not turn on", "Water did not turn off". */
internal data class TrackerDidNotChange(val change: TrackerChange) : LocalizedText {
    override fun resolve(language: AppLanguage): String {
        val name = dataStrings(language).trackers.tracker(change.key)
        val strings = settingsStrings(language)
        return if (change.on) strings.trackerDidNotTurnOn(name) else strings.trackerDidNotTurnOff(name)
    }
}
