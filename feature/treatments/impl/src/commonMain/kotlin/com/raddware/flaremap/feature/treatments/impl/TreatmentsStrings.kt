package com.raddware.flaremap.feature.treatments.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.data.treatments.TreatmentKind
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/** The texts of `feature:treatments`: the treatments list and the as-needed log (ADR 0012, L10N-02). */
public interface TreatmentsStrings {
    /** The top bar's title. */
    public val title: String

    public val addTreatment: String

    public val empty: String

    public val updating: String

    public val didNotLoad: String

    public val didNotUpdate: String

    public val tryAgain: String

    public val treatmentRemoved: String

    public val reload: String

    /** A treatment's status beside its dot. */
    public val active: String

    public val stopped: String

    public fun kind(kind: TreatmentKind): String

    /** What stands where the times would, for an as-needed treatment. */
    public val asNeeded: String

    /** The line of a treatment linked to no illness (S530). */
    public val notLinked: String

    public val log: AsNeeded

    /** The as-needed log (follow-up design, F9). */
    public interface AsNeeded {
        /** The chip for the time of the use. */
        public val now: String

        public val reason: String

        public val reasonHint: String

        /** The form's button and the row's action. */
        public val logUse: String

        public val reasonTooLong: String

        public val treatmentDidNotLoad: String

        public val removed: String

        public val back: String

        public val notSavedTitle: String

        public val notSavedBody: String

        public val notInUse: String

        /** The undo offer after a use (S533). */
        public val logged: String

        public val notRemoved: String

        public val discardTitle: String

        public val discardBody: String

        public val discard: String

        public val keepEditing: String
    }
}

/** This module's texts in [language]. */
public fun treatmentsStrings(language: AppLanguage): TreatmentsStrings =
    language.pick(english = EnglishTreatmentsStrings, arabic = ArabicTreatmentsStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentTreatmentsStrings(): TreatmentsStrings = treatmentsStrings(LocalAppLanguage.current)
