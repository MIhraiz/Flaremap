package com.raddware.flaremap.feature.treatments.api

import kotlinx.coroutines.flow.Flow

/** Where this feature can go; only `:composeApp` implements it (NAV-02). */
public interface TreatmentsNavigation {
    /** The treatment whose editor is open over the list, or `null` (ADR 0010, decision 1). */
    public val openTreatmentId: Flow<String?>

    /** Opens the editor of the treatment with [treatmentId]. */
    public fun openTreatment(treatmentId: String)

    /** Opens the editor of a new treatment. */
    public fun addTreatment()

    /** Opens the as-needed log of the treatment with [treatmentId]. */
    public fun openAsNeeded(treatmentId: String)

    /** Leaves the as-needed log numbered [opening]; covered, it leaves once it is on top. */
    public fun closeAsNeeded(opening: Int)

    /** Leaves the treatments list. */
    public fun closeTreatments()
}
