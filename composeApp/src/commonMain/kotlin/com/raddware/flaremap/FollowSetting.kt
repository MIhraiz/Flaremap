package com.raddware.flaremap

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How long a switch waits, after a read of its setting failed, before it reads the setting again (S797). */
internal val SETTING_READ_PAUSE: Duration = 5.seconds

/**
 * Collects [read] with [apply], and collects it again after a [pause], [SETTING_READ_PAUSE] long unless another is
 * given, each time it ends, until the caller is cancelled. A store's flow ends only after a failed read
 * (`SettingsStore.observe`), so one failure no longer stops the switch for the session: the setting is read again after
 * a pause, never in a tight loop, and a later change still applies.
 */
internal suspend fun <T> followSetting(
    read: () -> Flow<T>,
    pause: suspend () -> Unit = { delay(SETTING_READ_PAUSE) },
    apply: suspend (T) -> Unit,
): Nothing {
    while (true) {
        read().collect { apply(it) }
        pause()
    }
}
