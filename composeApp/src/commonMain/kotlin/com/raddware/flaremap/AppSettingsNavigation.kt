package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.feature.settings.api.AboutRoute
import com.raddware.flaremap.feature.settings.api.AppearanceRoute
import com.raddware.flaremap.feature.settings.api.DataRoute
import com.raddware.flaremap.feature.settings.api.LicencesRoute
import com.raddware.flaremap.feature.settings.api.LogsRoute
import com.raddware.flaremap.feature.settings.api.PrivacyRoute
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import com.raddware.flaremap.feature.settings.api.SettingsSectionId
import com.raddware.flaremap.feature.settings.api.TrackersRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * Where this feature's wishes lead; Koin binds it to [SettingsNavigation] (NAV-02, ADR 0005). It reads the shown stack
 * through [AppNavigator], whose mirror is a `Flow` with no composition (ADR 0010, decision 1).
 */
@Single
internal class AppSettingsNavigation(private val navigator: AppNavigator) : SettingsNavigation {
    override val appearanceIsOpen: Flow<Boolean> = navigator.topIs { it == AppearanceRoute }

    override val trackersIsOpen: Flow<Boolean> = navigator.topIs { it == TrackersRoute }

    override val privacyIsOpen: Flow<Boolean> = navigator.topIs { it == PrivacyRoute }

    override val storedIsOpen: Flow<Boolean> = navigator.topIs { it == DataRoute }

    override val logsIsOpen: Flow<Boolean> = navigator.topIs { it is LogsRoute }

    override val aboutIsOpen: Flow<Boolean> = navigator.topIs { it == AboutRoute || it == LicencesRoute }

    /** Replaces a section open already, with the licences above it, so Back returns to the list. */
    override fun open(section: SettingsSectionId) {
        navigator.navigateReplacing(section.route(), replaceRun = true) { it.isSettingsSection() }
    }

    /** Licences open above About, so Back returns to About. */
    override fun openLicences() {
        navigator.navigate(LicencesRoute)
    }

    override fun leaveList() {
        navigator.goBackFrom { it == SettingsRoute }
    }

    override fun leaveAppearance() {
        navigator.goBackFrom { it == AppearanceRoute }
    }

    override fun leaveTrackers() {
        navigator.goBackFrom { it == TrackersRoute }
    }

    override fun leavePrivacy() {
        navigator.goBackFrom { it == PrivacyRoute }
    }

    override fun leaveStored() {
        navigator.goBackFrom { it == DataRoute }
    }

    override fun leaveLogs() {
        navigator.goBackFrom { it is LogsRoute }
    }

    override fun leaveAbout() {
        navigator.goBackFrom { it == AboutRoute }
    }

    override fun leaveLicences() {
        navigator.goBackFrom { it == LicencesRoute }
    }
}

/** Whether the shown stack's top [matches], at once and after each change. */
private fun AppNavigator.topIs(matches: (NavKey?) -> Boolean): Flow<Boolean> = shownStackFlow
    .map { matches(it.lastOrNull()) }
    .distinctUntilChanged()

private fun SettingsSectionId.route(): NavKey = when (this) {
    SettingsSectionId.Appearance -> AppearanceRoute
    SettingsSectionId.Trackers -> TrackersRoute
    SettingsSectionId.Privacy -> PrivacyRoute
    SettingsSectionId.Stored -> DataRoute
    SettingsSectionId.Logs -> LogsRoute()
    SettingsSectionId.About -> AboutRoute
}

/** Whether this route is one of the sections that open beside the Settings list, or opens above one. */
private fun NavKey.isSettingsSection(): Boolean =
    this == LicencesRoute || this is LogsRoute || SettingsSectionId.entries.any { it.route() == this }
