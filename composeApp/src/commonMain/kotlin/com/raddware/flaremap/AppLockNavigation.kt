package com.raddware.flaremap

import com.raddware.flaremap.feature.lock.api.LockNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [LockNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppLockNavigation : LockNavigation
