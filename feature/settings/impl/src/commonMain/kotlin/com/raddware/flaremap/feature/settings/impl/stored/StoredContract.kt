package com.raddware.flaremap.feature.settings.impl.stored

import com.raddware.flaremap.core.data.inventory.DataCounts
import com.raddware.flaremap.core.data.inventory.ExportProgress
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.platform.DataPlace
import com.raddware.flaremap.feature.settings.impl.NoticeEntry

/**
 * What is stored (SPEC I3; settings design, `stored-content`, `-loading`, `-exporting`, `-failed`): how many records
 * of each kind the app holds for everyone (S877), where they are kept, and the export. The delete button comes with
 * the delete flow (S870).
 *
 * [place] says where the data is and [canExport] whether files can be saved here; both are fixed for the process, so
 * the first frame has them. [export] is where the export is. [notices] are messages shown while the screen stays,
 * cleared only by an intent (ADR 0010, decision 2; MVI-10).
 */
internal data class StoredState(
    val place: DataPlace,
    val canExport: Boolean,
    val phase: ScreenPhase = ScreenPhase.Loading,
    val counts: DataCounts = NoRecords,
    val export: ExportStep = ExportStep.Ready,
    val notices: List<NoticeEntry<StoredNotice>> = emptyList(),
    val noticeCount: Int = 0,
)

/** The counts before the first ones are read; `Loading` covers them. */
private val NoRecords = DataCounts(people = 0, illnesses = 0, checkIns = 0, meals = 0, sleep = 0, treatments = 0)

/** Where the export is; it starts again only from [Ready] or [Failed]. */
internal sealed interface ExportStep {
    /** None runs: the button waits. */
    data object Ready : ExportStep

    /**
     * One runs, from the tap to the answer of the system's save dialog, so the button is off. [progress] is how far
     * the reading is, `null` until it starts, such as while the device's unlock is asked for.
     */
    data class Running(val progress: ExportProgress? = null) : ExportStep

    /** The last one did not finish: the note with "Try again" shows until the next one starts. */
    data object Failed : ExportStep
}

/** A kind of record, in the order of the rows (S876: no photos until they can be stored). */
internal enum class StoredCategory {
    People,
    Illnesses,
    CheckIns,
    Meals,
    Sleep,
    Treatments,
}

/** How many records of [category] there are. */
internal fun DataCounts.of(category: StoredCategory): Int = when (category) {
    StoredCategory.People -> people
    StoredCategory.Illnesses -> illnesses
    StoredCategory.CheckIns -> checkIns
    StoredCategory.Meals -> meals
    StoredCategory.Sleep -> sleep
    StoredCategory.Treatments -> treatments
}

/** What the screen tells the user while it stays. The export's own toasts are sent by the Processor (ADR 0011). */
internal sealed interface StoredNotice {
    /** The counts stopped loading while they are shown, and they stay (MVI-02). */
    data object RefreshFailed : StoredNotice
}

/** The screen's own failures (UI-16), each worded by its error slot. A failure with no kind stays `Unexpected`. */
internal sealed interface StoredFailure : ScreenError.Specific {
    /** The counts did not load, one of them or all: nothing is shown (S886). */
    data object DidNotLoad : StoredFailure
}

internal sealed interface StoredIntent {
    /** A start intent: observes the counts. */
    data object Load : StoredIntent

    /** Clears the refresh notice, then loads again: "Try again" on the load failure. */
    data object Retry : StoredIntent

    /** "Export everything" and the failed note's "Try again": the unlock if App lock is on, the reading, the save. */
    data object Export : StoredIntent

    /** Removes the notice numbered [id], one the screen has sent: the other notices stay. */
    data class DismissNotice(val id: Int) : StoredIntent

    /** The top bar's Back. */
    data object Back : StoredIntent
}

internal sealed interface StoredPartial {
    data object Loading : StoredPartial

    data class Loaded(val counts: DataCounts) : StoredPartial

    /** The counts did not load; with them shown the Reducer makes it the refresh notice instead (MVI-02). */
    data class Failed(val error: ScreenError) : StoredPartial

    data object ExportStarted : StoredPartial

    data class ExportProgressed(val progress: ExportProgress) : StoredPartial

    /** The export ended with nothing more to say here: it was saved, given up, or its toast says why not. */
    data object ExportEnded : StoredPartial

    data object ExportFailed : StoredPartial

    data class NoticeCleared(val id: Int) : StoredPartial

    /** Removes every refresh notice: "Try again" on the load failure makes them stale. */
    data object RefreshNoticesCleared : StoredPartial
}
