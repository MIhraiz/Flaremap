package com.raddware.flaremap.feature.treatments.impl.list

import com.raddware.flaremap.core.data.treatments.TreatmentKind
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The treatments list (SPEC B5; treatments design, `HANDOFF.md` section 2, and follow-up F8): the active person's
 * treatments by name, active and stopped. [notice] is a message the entry sends as a toast and then clears with an
 * intent (ADR 0010, decision 2; MVI-10). [openTreatmentId] is the treatment whose editor is open over the list,
 * observed from navigation (ADR 0010, decision 1).
 */
internal data class TreatmentsState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val treatments: List<TreatmentRow> = emptyList(),
    val notice: TreatmentsNotice? = null,
    val openTreatmentId: String? = null,
)

/**
 * One treatment as the list shows it. [times] are minutes after local midnight, empty when [asNeeded]. [stopped] is
 * past its stop day; [canLog] is an as-needed treatment in use today, the only one a use can be logged for.
 */
internal data class TreatmentRow(
    val id: String,
    val name: String,
    val kind: TreatmentKind,
    val asNeeded: Boolean,
    val times: List<Int>,
    val stopped: Boolean,
    val canLog: Boolean,
    val illnesses: List<LinkedIllness>,
)

/** An illness a treatment is linked to, as its row names it (S530). */
internal data class LinkedIllness(val name: String, val accent: Accent, val shape: IdentityShape)

/** What the list tells the user while it stays; a newer notice replaces an older one (MVI-10). */
internal sealed interface TreatmentsNotice {
    /** A tapped treatment is no longer in the list ("This treatment was removed", "Reload", which is `Retry`). */
    data object TreatmentGone : TreatmentsNotice

    /** A use was asked of a treatment that can no longer be logged ("This treatment is not in use today"). */
    data object NotInUse : TreatmentsNotice

    /** Loading again failed while treatments are shown, which stay (MVI-02). */
    data object RefreshFailed : TreatmentsNotice
}

/** The list's own failures (ADR 0010, decision 2; UI-16). */
internal sealed interface TreatmentsFailure : ScreenError.Specific {
    /** The treatments did not load and nothing is shown ("Treatments did not load", "Try again"). */
    data object DidNotLoad : TreatmentsFailure
}

internal sealed interface TreatmentsIntent {
    /** A start intent: loads the treatments. */
    data object Load : TreatmentsIntent

    /** A start intent: follows which treatment's editor is open. */
    data object ObserveOpenTreatment : TreatmentsIntent

    /** Clears the notice, then loads again: "Try again", and the notices' actions. */
    data object Retry : TreatmentsIntent

    /** Opens the editor of the treatment with [id]. */
    data class Open(val id: String) : TreatmentsIntent

    /** Opens the as-needed log of the treatment with [id]. */
    data class LogUse(val id: String) : TreatmentsIntent

    /** "Add treatment". */
    data object Add : TreatmentsIntent

    /** The top bar's Back. */
    data object Back : TreatmentsIntent

    /** Clears the notice once its toast is sent. */
    data object DismissNotice : TreatmentsIntent
}

internal sealed interface TreatmentsPartial {
    data object Loading : TreatmentsPartial

    data class Loaded(val treatments: List<TreatmentRow>) : TreatmentsPartial

    /** The load failed; with treatments shown the Reducer makes it the refresh notice instead (MVI-02). */
    data class Failed(val error: ScreenError) : TreatmentsPartial

    /** A treatment that is no longer in the list was tapped. */
    data object TreatmentGone : TreatmentsPartial

    /** A use was asked of a listed treatment that can no longer be logged. */
    data object TreatmentNotInUse : TreatmentsPartial

    data object NoticeCleared : TreatmentsPartial

    data class OpenTreatmentChanged(val id: String?) : TreatmentsPartial
}
