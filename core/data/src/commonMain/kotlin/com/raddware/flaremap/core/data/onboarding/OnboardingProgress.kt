package com.raddware.flaremap.core.data.onboarding

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * How far onboarding is, and so where the app starts (ADR 0014, decision 1). What is stored is the step of an
 * unfinished onboarding; there is no "done" value, done is nothing stored. Every write finishes even if its caller is
 * cancelled (MVI-11).
 */
public interface OnboardingProgress {
    /**
     * Where the app starts now, then each change ([OnboardingRules.start]). Hidden people count as existing. A storage
     * failure is `AppError.Storage`, emitted once before the flow completes; collect it again to retry (ARCH-03).
     */
    public fun observeStart(): Flow<Outcome<StartPoint>>

    /** Stores [step] as the step the person is on. It may be stored before anyone exists: the name step does so. */
    public suspend fun moveTo(step: OnboardingStep): Outcome<Unit>

    /** Ends onboarding: no step is stored any more. */
    public suspend fun finish(): Outcome<Unit>
}
