package com.raddware.flaremap.feature.treatments.impl

import com.raddware.flaremap.core.data.treatments.TreatmentKind

/** [TreatmentsStrings] in English. */
internal object EnglishTreatmentsStrings : TreatmentsStrings, TreatmentsStrings.AsNeeded {
    override val title: String = "Treatments"
    override val addTreatment: String = "Add treatment"
    override val empty: String = "No treatments yet"
    override val updating: String = "Updating"
    override val didNotLoad: String = "Treatments did not load"
    override val didNotUpdate: String = "Treatments did not update"
    override val tryAgain: String = "Try again"
    override val treatmentRemoved: String = "This treatment was removed"
    override val reload: String = "Reload"
    override val active: String = "Active"
    override val stopped: String = "Stopped"

    override fun kind(kind: TreatmentKind): String = when (kind) {
        TreatmentKind.Med -> "Med"
        TreatmentKind.Cream -> "Cream"
        TreatmentKind.Supplement -> "Supplement"
        TreatmentKind.Therapy -> "Therapy"
    }

    override val asNeeded: String = "As needed"
    override val notLinked: String = "Not linked to an illness"
    override val log: TreatmentsStrings.AsNeeded get() = this

    override val now: String = "Now"
    override val reason: String = "Reason"
    override val reasonHint: String = "Optional"
    override val logUse: String = "Log use"
    override val reasonTooLong: String = "Use 200 characters or less"

    override val treatmentDidNotLoad: String = "The treatment did not load"
    override val removed: String = "This treatment was removed"
    override val back: String = "Back"
    override val notSavedTitle: String = "The use did not save"
    override val notSavedBody: String = "The time and the reason are still here."
    override val notInUse: String = "This treatment is not in use today"
    override val logged: String = "Use logged"
    override val notRemoved: String = "The use was not removed"
    override val discardTitle: String = "Discard changes?"
    override val discardBody: String = "Your reason won't be saved."
    override val discard: String = "Discard"
    override val keepEditing: String = "Keep editing"
}
