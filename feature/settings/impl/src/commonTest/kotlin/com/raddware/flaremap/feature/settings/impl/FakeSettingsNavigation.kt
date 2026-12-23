package com.raddware.flaremap.feature.settings.impl

import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import com.raddware.flaremap.feature.settings.api.SettingsSectionId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart

/** Records every call, in order, and gives the open sections that a test sets (NAV-02). */
internal class FakeSettingsNavigation : SettingsNavigation {
    /** Whether the test has Appearance open. */
    val appearanceOpen = MutableStateFlow(false)

    /** Whether the test has About open. */
    val aboutOpen = MutableStateFlow(false)

    /** Whether the test has Trackers open. */
    val trackersOpen = MutableStateFlow(false)

    /** Whether the test has Privacy and lock open. */
    val privacyOpen = MutableStateFlow(false)

    /** Whether the test has What is stored open. */
    val storedOpen = MutableStateFlow(false)

    /** Whether the test has Logs and reports open. */
    val logsOpen = MutableStateFlow(false)

    /** How many times the open sections have been collected. */
    var subscriptions = 0
        private set

    override val appearanceIsOpen: Flow<Boolean> = appearanceOpen.onStart { subscriptions++ }

    override val aboutIsOpen: Flow<Boolean> = aboutOpen.onStart { subscriptions++ }

    override val trackersIsOpen: Flow<Boolean> = trackersOpen.onStart { subscriptions++ }

    override val privacyIsOpen: Flow<Boolean> = privacyOpen.onStart { subscriptions++ }

    override val storedIsOpen: Flow<Boolean> = storedOpen.onStart { subscriptions++ }

    override val logsIsOpen: Flow<Boolean> = logsOpen.onStart { subscriptions++ }

    sealed interface Call {
        data class Open(val section: SettingsSectionId) : Call

        data object OpenLicences : Call

        data object LeaveList : Call

        data object LeaveAppearance : Call

        data object LeaveTrackers : Call

        data object LeavePrivacy : Call

        data object LeaveStored : Call

        data object LeaveLogs : Call

        data object LeaveAbout : Call

        data object LeaveLicences : Call
    }

    private val recorded = mutableListOf<Call>()

    val calls: List<Call> get() = recorded.toList()

    override fun open(section: SettingsSectionId) {
        recorded += Call.Open(section)
    }

    override fun openLicences() {
        recorded += Call.OpenLicences
    }

    override fun leaveList() {
        recorded += Call.LeaveList
    }

    override fun leaveAppearance() {
        recorded += Call.LeaveAppearance
    }

    override fun leaveTrackers() {
        recorded += Call.LeaveTrackers
    }

    override fun leavePrivacy() {
        recorded += Call.LeavePrivacy
    }

    override fun leaveStored() {
        recorded += Call.LeaveStored
    }

    override fun leaveLogs() {
        recorded += Call.LeaveLogs
    }

    override fun leaveAbout() {
        recorded += Call.LeaveAbout
    }

    override fun leaveLicences() {
        recorded += Call.LeaveLicences
    }
}
