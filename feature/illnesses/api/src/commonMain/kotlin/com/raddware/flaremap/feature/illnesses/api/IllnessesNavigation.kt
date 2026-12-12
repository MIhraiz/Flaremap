package com.raddware.flaremap.feature.illnesses.api

import kotlinx.coroutines.flow.Flow

/** Where the Illnesses feature can go; only `:composeApp` implements it (NAV-02). */
public interface IllnessesNavigation {
    /**
     * The id of the illness whose detail is open above the list, or `null`, derived from the back stack (ADR 0010,
     * decision 1). It gives the current value at once and each change after.
     */
    public val openIllnessId: Flow<String?>

    /** Opens the detail of an active illness, beside the list on a wide window. */
    public fun openIllness(illnessId: String)

    /** Opens an archived illness, which shows read-only with "Restore" (04-b4). */
    public fun openArchived(illnessId: String)

    /** Starts adding an illness: the templates and "Blank". */
    public fun addIllness()
}
