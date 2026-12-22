package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.onboarding.OnboardingProgress
import com.raddware.flaremap.core.data.onboarding.OnboardingRules
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * An [OnboardingProgress] over the people of [people] and the marker in [settings], choosing the start as the real one
 * does ([OnboardingRules.start]); [FakeSettingsStore.writes] has every step stored, in order. A read fails with
 * [readFailure] or the failure set on either fake, emitted once before the flow completes; a write fails with
 * [writeFailure] or [FakeSettingsStore.writeFailure] and stores nothing. While [writeGate] is set and not complete, a
 * write waits for it, so a test can act while a write runs.
 */
public class FakeOnboardingProgress(
    private val people: FakePersonRepository,
    private val settings: FakeSettingsStore,
) : OnboardingProgress {
    /** The error every later read fails with, or `null`. */
    public var readFailure: AppError? = null

    /** The error every later write fails with, or `null`. */
    public var writeFailure: AppError? = null

    /** What every later write waits for before it runs, or `null`. */
    public var writeGate: CompletableDeferred<Unit>? = null

    override fun observeStart(): Flow<Outcome<StartPoint>> = flow {
        val error = readFailure ?: people.failure ?: settings.readFailure
        if (error != null) {
            emit(Outcome.Failure(error))
        } else {
            // Both are read again at each change of either, so one start never mixes an old value with a new one.
            val starts = combine(people.state, settings.observe(SettingKey.OnboardingStep)) { _, _ ->
                OnboardingRules.start(people.people.isNotEmpty(), settings.valueOf(SettingKey.OnboardingStep))
            }
            emitAll(starts.distinctUntilChanged().map { Outcome.Success(it) })
        }
    }

    override suspend fun moveTo(step: OnboardingStep): Outcome<Unit> = store(OnboardingRules.markerOf(step))

    override suspend fun finish(): Outcome<Unit> = store(null)

    private suspend fun store(marker: String?): Outcome<Unit> {
        writeGate?.await()
        return writeFailure?.let { Outcome.Failure(it) } ?: settings.put(SettingKey.OnboardingStep, marker)
    }
}
