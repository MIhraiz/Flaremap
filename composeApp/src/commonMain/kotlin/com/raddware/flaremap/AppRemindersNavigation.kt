package com.raddware.flaremap

import com.raddware.flaremap.feature.reminders.api.RemindersNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [RemindersNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppRemindersNavigation : RemindersNavigation
