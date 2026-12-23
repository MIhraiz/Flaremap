package com.raddware.flaremap.feature.checkin.impl.form

import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.checkin.impl.CheckInStrings
import com.raddware.flaremap.feature.checkin.impl.checkInStrings

private const val ECZEMA_ID = "eczema"
private const val IBS_ID = "ibs"
private const val ITCH = 6
private const val SHOWERS = 2
private const val MINUTES = 45
private const val STOOL = 4

/**
 * The check-in's frames (UI-07; design 06): one illness filled from its last entry (`checkin-content`, the primary
 * state), two with a value changed (`-several`), the first entry (`-first`), none selected, saving, each failure's
 * banner, the discard question, no illness, loading, its own failures and the unknown one.
 */
internal class CheckInPreviewProvider : ThemedPreviewParameterProvider<CheckInState>() {
    override fun parameters(language: AppLanguage): Set<CheckInState> {
        val samples = checkInStrings(language).samples
        val person = CheckInPerson("p1", samples.person, isMe = false)
        val eczema = eczema(samples)
        val form = CheckInForm(setOf(ECZEMA_ID), eczema.last)
        val content = CheckInState(
            phase = ScreenPhase.Content(),
            person = person,
            illnesses = listOf(eczema, ibs(samples)),
            form = form,
            loaded = form,
        )
        val changed = content.copy(
            form = CheckInForm(setOf(ECZEMA_ID, IBS_ID), eczema.last + ("itch" to numberValue(ITCH + 2))),
        )
        return setOf(
            content,
            changed,
            content.copy(
                person = person.copy(isMe = true),
                illnesses = listOf(eczema.copy(last = emptyMap())),
                form = CheckInForm(setOf(ECZEMA_ID)),
            ),
            content.copy(form = form.copy(illnessIds = emptySet())),
            content.copy(step = CheckInStep.Saving),
            changed.copy(error = CheckInError.SaveFailed),
            changed.copy(error = CheckInError.EntryTaken(samples.ibs)),
            changed.copy(error = CheckInError.RefreshFailed),
            changed.copy(question = CheckInQuestion.Discard),
            CheckInState(phase = ScreenPhase.Empty, person = person),
            CheckInState(),
            CheckInState(phase = ScreenPhase.Error(CheckInFailure.DidNotLoad), person = person),
            CheckInState(phase = ScreenPhase.Error(CheckInFailure.PersonGone), person = person),
            CheckInState(phase = ScreenPhase.Error(ScreenError.Unexpected)),
        )
    }

    private fun eczema(samples: CheckInStrings.Samples) = CheckInIllness(
        id = ECZEMA_ID,
        name = samples.eczema,
        accent = Accent.Terracotta,
        shape = IdentityShape.Arch,
        metrics = listOf(
            CheckInMetric("itch", samples.itch, MetricType.Scale, unit = null),
            CheckInMetric("slept", samples.sleptWell, MetricType.YesNo, unit = null),
            CheckInMetric("showers", samples.showers, MetricType.Count, samples.showersUnit),
            CheckInMetric("scratching", samples.scratching, MetricType.Duration, unit = null),
            CheckInMetric("notes", samples.notes, MetricType.Note, unit = null),
        ),
        last = mapOf(
            "itch" to numberValue(ITCH),
            "slept" to answerValue(true),
            "showers" to numberValue(SHOWERS),
            "scratching" to numberValue(MINUTES),
            "notes" to ReadingValue.Text(samples.noteText),
        ),
    )

    private fun ibs(samples: CheckInStrings.Samples) = CheckInIllness(
        id = IBS_ID,
        name = samples.ibs,
        accent = Accent.Blue,
        shape = IdentityShape.Pill,
        metrics = listOf(CheckInMetric("stool", samples.stool, MetricType.Bristol, unit = null)),
        last = mapOf("stool" to numberValue(STOOL)),
    )
}
