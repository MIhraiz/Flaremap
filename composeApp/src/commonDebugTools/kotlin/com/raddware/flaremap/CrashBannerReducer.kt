package com.raddware.flaremap

import com.raddware.flaremap.core.mvi.Reducer

/**
 * The banner's only State writer (MVI-05). A new newest record shows the banner, also after a dismissal; a repeat of
 * the newest crash only raises its count, and the banner stays as it is (owner, 2026-12-04: "A different crash only";
 * ADR 0010). Dismissing hides the banner and leaves an open record open. There is no record to open without records.
 */
internal object CrashBannerReducer : Reducer<CrashBannerState, CrashBannerPartial> {
    override fun reduce(state: CrashBannerState, partial: CrashBannerPartial): CrashBannerState = when (partial) {
        is CrashBannerPartial.RecordsChanged -> {
            val newest = partial.records.firstOrNull()?.report
            val isNewCrash = newest != null && newest != state.records.firstOrNull()?.report
            state.copy(records = partial.records, isShown = newest != null && (isNewCrash || state.isShown))
        }

        CrashBannerPartial.Dismissed -> state.copy(isShown = false)

        CrashBannerPartial.RecordOpened -> state.copy(isRecordOpen = state.records.isNotEmpty())

        CrashBannerPartial.RecordClosed -> state.copy(isRecordOpen = false)
    }
}
