package com.raddware.flaremap.feature.illnesses.impl.metric

import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.illnesses.impl.illnessesStrings

/**
 * The metric editor's frames (UI-07): a new metric first (the primary state), a stored count, one whose unit and one
 * whose type was changed, a type with no settings, a taken name, each dialog, loading, the lost request and the
 * unknown failure.
 */
internal class MetricEditorPreviewProvider : ThemedPreviewParameterProvider<MetricEditorState>() {
    override fun parameters(language: AppLanguage): Set<MetricEditorState> {
        val samples = illnessesStrings(language).samples
        val count = MetricForm(type = MetricType.Count, name = samples.itch)
        val editing = MetricEditorState(
            phase = ScreenPhase.Content(),
            form = count,
            loaded = count,
            stored = count.details,
            otherNames = listOf(samples.redness),
        )
        return setOf(
            MetricEditorState(phase = ScreenPhase.Content(), isNew = true),
            editing,
            editing.copy(form = count.copy(unit = samples.puffs)),
            editing.copy(form = count.copy(type = MetricType.Duration)),
            editing.copy(form = count.copy(type = MetricType.Photo)),
            editing.copy(form = count.copy(name = samples.redness)),
            editing.copy(question = MetricEditorQuestion.Discard),
            editing.copy(question = MetricEditorQuestion.Remove(samples.itch, saved = true)),
            editing.copy(stored = null, question = MetricEditorQuestion.Remove(samples.itch, saved = false)),
            editing.copy(question = MetricEditorQuestion.RequestLost),
            MetricEditorState(),
            MetricEditorState(phase = ScreenPhase.Error(MetricEditorFailure.RequestLost)),
            MetricEditorState(phase = ScreenPhase.Error(ScreenError.Unexpected)),
        )
    }
}
