package com.raddware.flaremap.feature.settings.impl.stored

import com.raddware.flaremap.core.data.inventory.DataCounts
import com.raddware.flaremap.core.data.inventory.ExportProgress
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.platform.DataPlace

/**
 * The screen's frames (UI-07): the counts first (the primary state, `stored-content`), then an export that waits for
 * the unlock and one that reads (`stored-exporting`), one that did not finish (`stored-failed`), the iPhone's and the
 * desktop's wording, a platform that cannot save files, loading, its own failure and the unknown failure.
 */
internal class StoredPreviewProvider : ThemedPreviewParameterProvider<StoredState>() {
    override fun parameters(language: AppLanguage): Set<StoredState> {
        val content = StoredState(
            place = DataPlace.PhoneOnly,
            canExport = true,
            phase = ScreenPhase.Content(),
            counts = DataCounts(people = 3, illnesses = 4, checkIns = 2_100, meals = 412, sleep = 365, treatments = 6),
        )
        return setOf(
            content,
            content.copy(export = ExportStep.Running()),
            content.copy(export = ExportStep.Running(ExportProgress(done = 804, total = 2_100))),
            content.copy(export = ExportStep.Failed),
            content.copy(place = DataPlace.PhoneAndItsBackups),
            content.copy(place = DataPlace.ComputerAndItsBackups),
            content.copy(canExport = false),
            content.copy(phase = ScreenPhase.Loading),
            content.copy(phase = ScreenPhase.Error(StoredFailure.DidNotLoad)),
            content.copy(phase = ScreenPhase.Error(ScreenError.Unexpected)),
        )
    }
}
