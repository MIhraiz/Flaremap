package com.raddware.flaremap.feature.illnesses.impl.templates

import com.raddware.flaremap.core.data.dataStrings
import com.raddware.flaremap.core.data.illnesses.MetricKey
import com.raddware.flaremap.core.data.illnesses.TemplateKey
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The screen's frames (UI-07): the five templates and Blank first, then loading, its own failure, the unknown failure
 * and refreshing. The names are the built-in data's own, in the preview's language (S749).
 */
internal class TemplatesPreviewProvider : ThemedPreviewParameterProvider<TemplatesState>() {
    override fun parameters(language: AppLanguage): Set<TemplatesState> {
        val names = dataStrings(language).templates
        fun option(template: TemplateKey, vararg metrics: MetricKey) =
            TemplateOption(template.name, names.template(template), metrics.map(names::metric))
        val content = TemplatesState(
            phase = ScreenPhase.Content(),
            templates = listOf(
                option(
                    TemplateKey.Eczema,
                    MetricKey.Itch,
                    MetricKey.AffectedAreas,
                    MetricKey.SkinSoreness,
                    MetricKey.SleepDisturbedByItching,
                    MetricKey.SkinPhoto,
                    MetricKey.Notes,
                ),
                option(
                    TemplateKey.Ibs,
                    MetricKey.AbdominalPain,
                    MetricKey.Bloating,
                    MetricKey.StoolType,
                    MetricKey.BowelMovements,
                    MetricKey.Urgency,
                    MetricKey.Notes,
                ),
                option(
                    TemplateKey.Migraine,
                    MetricKey.HeadacheIntensity,
                    MetricKey.HeadacheDuration,
                    MetricKey.Nausea,
                    MetricKey.LightOrSoundSensitivity,
                    MetricKey.Aura,
                    MetricKey.Notes,
                ),
                option(
                    TemplateKey.Asthma,
                    MetricKey.Breathlessness,
                    MetricKey.Cough,
                    MetricKey.NightTimeSymptoms,
                    MetricKey.RescueInhalerUse,
                    MetricKey.Notes,
                ),
                option(
                    TemplateKey.Acne,
                    MetricKey.NewBreakouts,
                    MetricKey.SkinSoreness,
                    MetricKey.AffectedAreas,
                    MetricKey.SkinPhoto,
                    MetricKey.Notes,
                ),
            ),
        )
        return setOf(
            content,
            TemplatesState(phase = ScreenPhase.Loading),
            TemplatesState(phase = ScreenPhase.Error(TemplatesFailure.DidNotLoad)),
            TemplatesState(phase = ScreenPhase.Error(ScreenError.Unexpected)),
            content.copy(phase = ScreenPhase.Content(isRefreshing = true)),
        )
    }
}
