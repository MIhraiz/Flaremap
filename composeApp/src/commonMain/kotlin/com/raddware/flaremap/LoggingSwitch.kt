package com.raddware.flaremap

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.logging.LogControl
import org.koin.core.annotation.Single

/** The stored text of [SettingKey.LoggingEnabled]: on. */
internal const val LOGGING_ON: String = "true"

/** The stored text of [SettingKey.LoggingEnabled]: off. */
internal const val LOGGING_OFF: String = "false"

/**
 * Drives [LogControl] from the stored logging setting, so `core:logging` does not depend on `core:data` (ADR 0008,
 * decision D1). Not set is on, because logging is on by default. A failed read, or a stored text that is neither
 * [LOGGING_ON] nor [LOGGING_OFF], leaves the choice unknown (`settingUnreadable()`) until the setting is read again,
 * when [follow] starts again (the root's effect restarts): meanwhile log lines are dropped and a crash is still
 * recorded. Once the choice is known, a later failure changes nothing.
 */
@Single
internal class LoggingSwitch(private val settings: SettingsStore, private val control: LogControl) {
    /** Applies the setting and each change of it, until the caller is cancelled or a read fails. */
    suspend fun follow() {
        settings.observe(SettingKey.LoggingEnabled).collect { outcome ->
            when (outcome) {
                is Outcome.Failure -> control.settingUnreadable()

                is Outcome.Success -> when (outcome.value) {
                    null, LOGGING_ON -> control.setEnabled(true)
                    LOGGING_OFF -> control.setEnabled(false)
                    else -> control.settingUnreadable()
                }
            }
        }
    }
}
