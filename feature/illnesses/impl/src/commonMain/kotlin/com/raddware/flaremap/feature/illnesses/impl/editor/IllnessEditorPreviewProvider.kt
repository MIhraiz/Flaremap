package com.raddware.flaremap.feature.illnesses.impl.editor

import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.illnesses.impl.illnessesStrings

/**
 * The editor's frames (UI-07): a saved illness with three metrics first (the primary state), a new one from a template,
 * a blank one, an archived one, saving, each error banner, the archive question, the discard question, loading, each
 * of its own failures and the unknown failure.
 */
internal class IllnessEditorPreviewProvider : ThemedPreviewParameterProvider<IllnessEditorState>() {
    override fun parameters(language: AppLanguage): Set<IllnessEditorState> {
        val samples = illnessesStrings(language).samples
        val form = IllnessForm(
            name = samples.eczema,
            accent = Accent.Blue,
            shape = IdentityShape.Arch,
            metrics = listOf(
                draft("m1", MetricType.Scale, samples.itch, required = true, MetricDirection.Lower),
                draft("m2", MetricType.YesNo, samples.redness, required = false, MetricDirection.None),
                draft("m3", MetricType.Duration, samples.sleep, required = false, MetricDirection.Higher),
            ),
        )
        val editing = IllnessEditorState(phase = ScreenPhase.Content(), illnessId = "i1", form = form, loaded = form)
        return setOf(
            editing,
            editing.copy(illnessId = null),
            IllnessEditorState(phase = ScreenPhase.Content()),
            editing.copy(archived = true),
            editing.copy(work = IllnessEditorWork.Saving),
            editing.copy(error = IllnessEditorError.SaveFailed),
            editing.copy(error = IllnessEditorError.NameMissing),
            editing.copy(error = IllnessEditorError.MetricNameTaken(samples.itch)),
            editing.copy(error = IllnessEditorError.ArchiveFailed),
            editing.copy(archived = true, error = IllnessEditorError.RestoreFailed),
            editing.copy(error = IllnessEditorError.RefreshFailed),
            editing.copy(confirm = IllnessEditorConfirm.Archive(samples.eczema)),
            editing.copy(form = form.copy(name = "${samples.eczema}+"), confirm = IllnessEditorConfirm.Discard()),
            IllnessEditorState(illnessId = "i1"),
            IllnessEditorState(phase = ScreenPhase.Error(IllnessEditorFailure.DidNotLoad), illnessId = "i1"),
            IllnessEditorState(phase = ScreenPhase.Error(IllnessEditorFailure.Removed), illnessId = "i1"),
            IllnessEditorState(phase = ScreenPhase.Error(IllnessEditorFailure.TemplateGone)),
            IllnessEditorState(phase = ScreenPhase.Error(ScreenError.Unexpected), illnessId = "i1"),
        )
    }

    private fun draft(key: String, type: MetricType, name: String, required: Boolean, direction: MetricDirection) =
        DraftMetric(key, key, MetricDetails(type, name, required, direction, unit = null))
}
