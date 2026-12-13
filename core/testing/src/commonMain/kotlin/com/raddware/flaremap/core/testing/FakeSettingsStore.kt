package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * A [SettingsStore] in memory for tests. Each key keeps its text, which [put] changes and every collector of [observe]
 * follows. Set [readFailure] or [writeFailure] to make the later reads or writes fail; a failed read is emitted once
 * and the flow then completes, as the real store's does. A failed write stores nothing.
 */
public class FakeSettingsStore(initial: Map<SettingKey, String> = emptyMap()) : SettingsStore {
    private val values = SettingKey.entries.associateWith { MutableStateFlow(initial[it]) }
    private val written = mutableListOf<Pair<SettingKey, String?>>()

    /** The error every later read fails with, or `null`. */
    public var readFailure: AppError? = null

    /** The error every later write fails with, or `null`. */
    public var writeFailure: AppError? = null

    /** Every write that succeeded, oldest first. */
    public val writes: List<Pair<SettingKey, String?>> get() = written.toList()

    /** The text now stored under [key], or `null`. */
    public fun valueOf(key: SettingKey): String? = values.getValue(key).value

    override fun observe(key: SettingKey): Flow<Outcome<String?>> = flow {
        val error = readFailure
        if (error != null) {
            emit(Outcome.Failure(error))
        } else {
            emitAll(values.getValue(key).map { Outcome.Success(it) })
        }
    }

    override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> {
        val error = writeFailure
        if (error != null) return Outcome.Failure(error)
        values.getValue(key).value = value
        written += key to value
        return Outcome.Success(Unit)
    }
}
