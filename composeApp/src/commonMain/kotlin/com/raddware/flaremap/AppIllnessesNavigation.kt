package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.feature.illnessdetail.api.IllnessDetailRoute
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute
import com.raddware.flaremap.feature.illnesses.api.ThresholdRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * Where the Illnesses list's wishes lead; Koin binds it to [IllnessesNavigation] (NAV-02, ADR 0005). It reads the
 * shown stack through [AppNavigator], whose mirror is a `Flow` with no composition (ADR 0010, decision 1).
 *
 * On a wide window the list stays beside what it opened, so it can open something else over it. That takes the place of
 * all that is in the pane, an editor and the templates under it included, so Back returns to the list; the navigator
 * asks first if an editor there has unsaved changes (ADR 0004, amendment of 2026-12-20).
 */
@Single
internal class AppIllnessesNavigation(private val navigator: AppNavigator) : IllnessesNavigation {
    /** Numbers every illness editor, also one opened from outside the list, as onboarding's end opens "Other". */
    val openings = EditorOpenings(navigator) { (it as? IllnessEditorRoute)?.opening }

    /** The shown stack's top illness, as a detail or in the editor, also under the metric editor; otherwise `null`. */
    override val openIllnessId: Flow<String?> = navigator.shownStackFlow
        .map { stack -> stack.lastOrNull { it !is MetricEditorRoute }?.shownIllnessId }
        .distinctUntilChanged()

    /** Nothing when the illness is open already, as its detail or in the editor. */
    override fun openIllness(illnessId: String) {
        openInPane(IllnessDetailRoute(illnessId)) { it.shownIllnessId == illnessId }
    }

    override fun openArchived(illnessId: String) {
        val route = IllnessEditorRoute(illnessId = illnessId, opening = openings.next())
        openInPane(route) { it.shownIllnessId == illnessId }
    }

    /** A second tap while the templates are on top does nothing, as "Add person" does, even queued with the first. */
    override fun addIllness() {
        openInPane(AddIllnessRoute) { it is AddIllnessRoute }
    }

    /** Pushes the editor over the templates, so Back returns to them; a second tap queued with it does nothing. */
    override fun addIllnessFromTemplate(templateKey: String) {
        val route = IllnessEditorRoute(templateKey = templateKey, opening = openings.next())
        navigator.navigateUnlessOnTop(route) { it is IllnessEditorRoute }
    }

    override fun addBlankIllness() {
        navigator.navigateUnlessOnTop(IllnessEditorRoute(opening = openings.next())) { it is IllnessEditorRoute }
    }

    override fun closeTemplates() {
        navigator.goBackFrom { it is AddIllnessRoute }
    }

    override fun openMetric(requestKey: String) {
        navigator.navigateUnlessOnTop(MetricEditorRoute(requestKey)) { it is MetricEditorRoute }
    }

    /**
     * Only the editor of [requestKey] leaves, not another metric editor. Covered by the check-in pane, it leaves once
     * that closes (ADR 0004, amendment of 2026-12-20).
     */
    override fun closeMetric(requestKey: String) {
        val route = MetricEditorRoute(requestKey)
        navigator.goBackFrom(leaving = { it == route }, alsoLeaving = { false }, waitsIfCovered = true)
    }

    override fun openThreshold(illnessId: String) {
        navigator.navigateUnlessOnTop(ThresholdRoute(illnessId)) { it is ThresholdRoute }
    }

    /**
     * After adding, the templates under the editor leave with it; a screen not opened from them stays. Covered by the
     * check-in pane, the editor leaves once that closes (ADR 0004, amendment of 2026-12-20). Only the editor numbered
     * [opening] leaves, so with two editors live the other one stays (S1044).
     */
    override fun closeEditor(opening: Int, afterAdding: Boolean) {
        navigator.goBackFrom(
            leaving = { it is IllnessEditorRoute && it.opening == opening },
            alsoLeaving = { afterAdding && it is AddIllnessRoute },
            waitsIfCovered = true,
        )
    }

    /** Opens [route] from the list, in place of all it opened before, unless what is on top [isOpen] already. */
    private fun openInPane(route: NavKey, isOpen: (NavKey) -> Boolean) {
        navigator.navigateReplacing(route, replaceRun = true, unlessOnTop = isOpen) {
            it is IllnessDetailRoute || it is IllnessEditorRoute || it is AddIllnessRoute
        }
    }
}

/** The saved illness this route shows, or `null` for a new one and any other route. */
private val NavKey.shownIllnessId: String?
    get() = when (this) {
        is IllnessDetailRoute -> illnessId
        is IllnessEditorRoute -> illnessId
        else -> null
    }
