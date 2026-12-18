package com.raddware.flaremap.feature.settings.impl.privacy

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.people.ShowEveryone
import com.raddware.flaremap.core.platform.DeviceLock
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.ScreenMasking
import com.raddware.flaremap.feature.settings.impl.choice.failureOf
import com.raddware.flaremap.feature.settings.impl.choice.text
import com.raddware.flaremap.feature.settings.impl.choice.texts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.transformWhile
import org.koin.core.annotation.Single

/** Where Privacy and lock gets what it shows and stores what the user changes. */
internal interface PrivacySettings {
    /**
     * What the device's lock offers, what masking covers, the stored settings and everyone, again for each change of a
     * setting or a person; the device's lock is read again for each. A failed read is a failure that ends the stream.
     */
    fun observe(): Flow<Outcome<PrivacyValues>>

    /** What the device's lock offers now (S796). */
    suspend fun availability(): LockAvailability

    /**
     * Stores [change]. Turning the lock off shows everyone again and stores the lock as off in one transaction
     * (S767): both are kept or neither is, so a failure leaves the lock on with nobody shown, and leaving the screen
     * between the two changes nothing (MVI-11).
     */
    suspend fun save(change: PrivacyChange): Outcome<Unit>
}

/** The settings in the store and the people in their repository; the device's lock is read with each value. */
@Single
internal class StoredPrivacySettings(
    private val settings: SettingsStore,
    private val people: PersonRepository,
    private val showEveryone: ShowEveryone,
    private val lock: DeviceLock,
    private val masking: ScreenMasking,
) : PrivacySettings {
    override fun observe(): Flow<Outcome<PrivacyValues>> = combine(
        settings.texts(SettingKey.LockOn),
        settings.texts(SettingKey.LockTimeout),
        settings.texts(SettingKey.MaskScreens),
        people.observeVisible(),
    ) { lockOn, timeout, masked, everyone ->
        when (everyone) {
            is Outcome.Failure -> Outcome.Failure(everyone.error)

            is Outcome.Success -> failureOf(lockOn, timeout, masked) ?: Outcome.Success(
                PrivacyValues(
                    lock = lock.availability(),
                    masking = masking.coverage,
                    lockOn = privacyOn(lockOn.text()),
                    timeout = lockTimeoutOf(timeout.text()),
                    masked = privacyOn(masked.text()),
                    people = everyone.value.map(Person::toPrivacyPerson),
                ),
            )
        }
    }.transformWhile { outcome ->
        emit(outcome)
        outcome is Outcome.Success
    }

    override suspend fun availability(): LockAvailability = lock.availability()

    override suspend fun save(change: PrivacyChange): Outcome<Unit> = when (change) {
        is PrivacyChange.Lock ->
            if (change.on) {
                settings.put(SettingKey.LockOn, PRIVACY_ON)
            } else {
                showEveryone.andStore(SettingKey.LockOn, PRIVACY_OFF)
            }

        is PrivacyChange.Timeout -> settings.put(SettingKey.LockTimeout, change.timeout.storedText)

        is PrivacyChange.Mask -> settings.put(SettingKey.MaskScreens, if (change.on) PRIVACY_ON else PRIVACY_OFF)

        is PrivacyChange.Hide -> people.setHidden(change.personId, change.hidden)
    }
}

private fun Person.toPrivacyPerson() = PrivacyPerson(
    id = id,
    name = name,
    accent = accent,
    shape = shape,
    isMe = relation == Relation.Me,
    hidden = hidden,
)
