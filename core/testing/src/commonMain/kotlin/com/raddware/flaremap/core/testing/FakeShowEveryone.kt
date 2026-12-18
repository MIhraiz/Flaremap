package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.people.ShowEveryone

/**
 * A [ShowEveryone] over the fakes [people] and [settings], all or nothing as the real one: it fails with [failure], or
 * with the failure set on either fake ([FakePersonRepository.failure], [FakeSettingsStore.writeFailure]), before it
 * changes anything; otherwise it shows everyone and stores the setting, with no suspension between the two.
 */
public class FakeShowEveryone(private val people: FakePersonRepository, private val settings: FakeSettingsStore) :
    ShowEveryone {
    /** Makes every later call fail with this error, and change nothing, until set back to `null`. */
    public var failure: AppError? = null

    override suspend fun andStore(key: SettingKey, value: String): Outcome<Unit> {
        val error = failure ?: people.failure ?: settings.writeFailure
        if (error != null) return Outcome.Failure(error)
        for (person in people.people.filter { it.hidden }) people.setHidden(person.id, hidden = false)
        return settings.put(key, value)
    }
}
