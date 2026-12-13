package com.raddware.flaremap.feature.settings.impl.choice

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.transformWhile

/**
 * The stored text of [key], then each change, as a [Flow] that ends after the first failure: the store emits a storage
 * failure once and completes, and a flow combined with others must not go on past it with its last value.
 */
internal fun SettingsStore.texts(key: SettingKey): Flow<Outcome<String?>> = observe(key).transformWhile { outcome ->
    emit(outcome)
    outcome is Outcome.Success
}

/** The first failure among [outcomes], or `null` when every read succeeded. */
internal fun failureOf(vararg outcomes: Outcome<String?>): Outcome.Failure? =
    outcomes.filterIsInstance<Outcome.Failure>().firstOrNull()

/** The text of a read that succeeded; `null` for not set, and for a failed read, which [failureOf] reports. */
internal fun Outcome<String?>.text(): String? = (this as? Outcome.Success)?.value
