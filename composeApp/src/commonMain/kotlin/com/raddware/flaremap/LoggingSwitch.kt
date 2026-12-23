package com.raddware.flaremap

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.whenOpen
import com.raddware.flaremap.core.logging.LogControl
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Single

/** The stored text of [SettingKey.LoggingEnabled]: on. */
internal const val LOGGING_ON: String = "true"

/** The stored text of [SettingKey.LoggingEnabled]: off. */
internal const val LOGGING_OFF: String = "false"

/**
 * Drives [LogControl] from the stored logging setting, so `core:logging` does not depend on `core:data` (ADR 0008,
 * decision D1). Not set is on, because logging is on by default. A failed read, or a stored text that is neither
 * [LOGGING_ON] nor [LOGGING_OFF], leaves the choice unknown (`settingUnreadable()`) until the setting is read again,
 * [SETTING_READ_PAUSE] after a failed read (S797): meanwhile log lines are dropped and a crash is still recorded. Once
 * the choice is known, a later failure changes nothing, and the next read that succeeds applies. Data that cannot be
 * opened is as a failed read: the setting is not read, and is once the data opens (ADR 0015).
 */
@Single
internal class LoggingSwitch(
    private val settings: SettingsStore,
    private val opening: DataOpening,
    private val control: LogControl,
) {
    /** Applies the setting and each change, reading it again after a failed read, until the caller is cancelled. */
    suspend fun follow(): Nothing {
        if (opening.state.first { it != DataState.NotTried } is DataState.Refused) control.settingUnreadable()
        followSetting({ opening.whenOpen { settings.observe(SettingKey.LoggingEnabled) } }) { outcome ->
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
