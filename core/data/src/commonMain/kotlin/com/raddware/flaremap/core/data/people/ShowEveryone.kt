package com.raddware.flaremap.core.data.people

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey

/**
 * Shows every hidden person again and stores one setting, in one transaction: both are kept or neither is, and the
 * write finishes even if the caller is cancelled (MVI-11). Turning the app lock off is this with the lock's setting
 * stored as off, so the lock is never left on with everyone shown, nor off with someone still hidden (S767).
 */
public interface ShowEveryone {
    /** Shows everyone and stores [value] under [key]; a failure of either keeps neither. */
    public suspend fun andStore(key: SettingKey, value: String): Outcome<Unit>
}
