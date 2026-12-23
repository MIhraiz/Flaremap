package com.raddware.flaremap.feature.illnesses.api

import kotlinx.coroutines.flow.Flow

/** Where the Illnesses feature can go; only `:composeApp` implements it (NAV-02). */
public interface IllnessesNavigation {
    /**
     * The id of the saved illness that is open above the list, its detail or its editor, or `null`, derived from the
     * back stack (ADR 0010, decision 1; S997). It gives the current value at once and each change after.
     */
    public val openIllnessId: Flow<String?>

    /**
     * Opens the detail of an active illness, beside the list on a wide window. This, [openArchived] and [addIllness]
     * take the place of what the list opened before, and do nothing when the same is open already (ADR 0004, amendment
     * of 2026-12-20).
     */
    public fun openIllness(illnessId: String)

    /** Opens an archived illness, which shows read-only with "Restore" (04-b4). */
    public fun openArchived(illnessId: String)

    /** Starts adding an illness: the templates and "Blank". */
    public fun addIllness()

    /**
     * Opens the illness editor prefilled with the template whose key is [templateKey] (an `IllnessTemplate.key`), from
     * the templates screen. Nothing happens while an editor is already on top.
     */
    public fun addIllnessFromTemplate(templateKey: String)

    /** Opens the illness editor with no template, from the templates screen; nothing happens while one is on top. */
    public fun addBlankIllness()

    /** Leaves the templates screen for the screen below it; the one way out of it (NAV-06). */
    public fun closeTemplates()

    /**
     * Opens the metric editor for the illness editor's request [requestKey]; nothing happens while a metric editor is
     * already on top.
     */
    public fun openMetric(requestKey: String)

    /**
     * Leaves the metric editor of [requestKey] for the illness editor under it; the one way out of it (NAV-06). The
     * editor names its own request, so no other screen leaves in its place.
     */
    public fun closeMetric(requestKey: String)

    /** Opens the flare threshold of the saved illness [illnessId]; nothing happens while one is already on top. */
    public fun openThreshold(illnessId: String)

    /**
     * Leaves the illness editor; the one way out of it (NAV-06). With [afterAdding], once a new illness is saved, the
     * templates screen it was opened from leaves with it in the same change, so the user lands on the Illnesses list
     * (owner, 2026-12-18, S803). The editor names its own route's [opening] number, so with two editors live the other
     * one stays.
     */
    public fun closeEditor(opening: Int, afterAdding: Boolean = false)
}
