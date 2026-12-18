package com.raddware.flaremap.feature.illnesses.impl.templates

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The templates screen, "Add illness" (SPEC A2; illness profiles design, `HANDOFF.md` section 2): one row per template
 * with its metric names, then "Blank". Blank is always offered, so a list of no templates is still `Content`, never
 * `Empty`. [notice] is a message the entry sends as a toast and then clears with an intent (ADR 0010, decision 2;
 * MVI-10).
 */
internal data class TemplatesState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val templates: List<TemplateOption> = emptyList(),
    val notice: TemplatesNotice? = null,
)

/**
 * One template as the screen offers it: its [key] (an `IllnessTemplate.key`), its [name] and the names of its metrics
 * in order, in the app language of the moment (ADR 0012, L10N-06). They are content copied from the built-in data.
 */
internal data class TemplateOption(val key: String, val name: String, val metricNames: List<String>)

/**
 * What the screen tells the user while it stays. It carries an action, so it is State, not an Effect (MVI-10); the
 * entry sends it as a toast, then clears it.
 */
internal sealed interface TemplatesNotice {
    /** Loading again failed while templates are shown, which stay ("Templates did not update", "Try again"; MVI-02). */
    data object RefreshFailed : TemplatesNotice
}

/**
 * The screen's own failures (ADR 0010, decision 2; UI-16), each worded by its error slot. A failure the code has no
 * kind for stays `ScreenError.Unexpected`.
 */
internal sealed interface TemplatesFailure : ScreenError.Specific {
    /** The templates did not load and nothing is shown ("Templates did not load", "Try again"). */
    data object DidNotLoad : TemplatesFailure
}

internal sealed interface TemplatesIntent {
    /** A start intent: loads the templates, and again whenever the app language changes. */
    data object Load : TemplatesIntent

    /** Clears the notice, then loads again: "Try again", and the notice's action. */
    data object Retry : TemplatesIntent

    /** Opens the editor prefilled with the template with [key]. */
    data class Pick(val key: String) : TemplatesIntent

    /** Opens the editor with no template. */
    data object Blank : TemplatesIntent

    /** Leaves the screen: Close. */
    data object Close : TemplatesIntent

    /** Clears the notice once its toast is sent. */
    data object DismissNotice : TemplatesIntent
}

internal sealed interface TemplatesPartial {
    data object Loading : TemplatesPartial

    data class Loaded(val templates: List<TemplateOption>) : TemplatesPartial

    /** The load failed; with templates shown the Reducer makes it the refresh notice instead (MVI-02). */
    data class Failed(val error: ScreenError) : TemplatesPartial

    data object NoticeCleared : TemplatesPartial
}
