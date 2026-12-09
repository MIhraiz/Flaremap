package com.raddware.flaremap.core.data.treatments

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/**
 * The treatments and doses of each person (SPEC B5). Every call is scoped to one person (DATA-04). Every write runs to
 * the end even if its caller is cancelled (MVI-11). A storage failure is `AppError.Storage`; a flow emits it once and
 * completes (ARCH-03). `AppError.Invalid` means what was given cannot be saved ([TreatmentRules]) and nothing changes;
 * `AppError.NotFound` is an unknown person, treatment or dose.
 */
public interface TreatmentRepository {
    /** The person's treatments, active and stopped, by name, then each change. */
    public fun observe(personId: String): Flow<Outcome<List<Treatment>>>

    public suspend fun create(personId: String, details: TreatmentDetails): Outcome<Treatment>

    /** Replaces what the treatment holds; its logged doses stay. A stop date is how a treatment is stopped. */
    public suspend fun update(treatmentId: String, details: TreatmentDetails): Outcome<Treatment>

    /** Deletes the treatment and every dose logged for it; [doseCount] says how many that is. */
    public suspend fun delete(treatmentId: String): Outcome<Unit>

    /** How many doses are logged for the treatment, for the delete dialog. */
    public suspend fun doseCount(treatmentId: String): Outcome<Int>

    /** The doses with a local day from [fromDay] to [toDay], both included, earliest first, then each change. */
    public fun observeDoses(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<Dose>>>

    /**
     * Marks one scheduled dose, the treatment's time [minute] on local day [day], taken or skipped, now; marking it
     * again changes the mark. Nothing else is marked or inferred (owner, 2026-12-09, Q13a). Skip asks no reason (Q13c).
     * `AppError.Invalid` when there is no such scheduled dose, or its day is in the future or over 30 days back.
     */
    public suspend fun mark(
        treatmentId: String,
        day: Long,
        minute: Int,
        status: DoseStatus,
        zoneId: String,
    ): Outcome<Dose>

    /** Logs one use of an as-needed treatment at [at], with an optional [reason]. */
    public suspend fun logAsNeeded(treatmentId: String, at: Instant, zoneId: String, reason: String?): Outcome<Dose>

    /** Removes a mark or an as-needed use (Undo). */
    public suspend fun deleteDose(doseId: String): Outcome<Unit>

    /** Whether that exact scheduled dose is marked, taken or skipped: what "skip if taken" asks (Q13a). */
    public suspend fun isMarked(treatmentId: String, day: Long, minute: Int): Outcome<Boolean>

    /** What the Next treatment card shows now in zone [zoneId], by [TreatmentRules.next]; empty for nothing due. */
    public suspend fun next(personId: String, zoneId: String): Outcome<List<ScheduledDose>>
}
