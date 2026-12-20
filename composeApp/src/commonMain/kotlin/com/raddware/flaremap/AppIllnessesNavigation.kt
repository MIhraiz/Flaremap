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
    private val openings = EditorOpenings(navigator)

    /** The shown stack's top illness, as a detail or in the editor, also under the metric editor; otherwise `null`. */
    override val openIllnessId: Flow<String?> = navigator.shownStackFlow
        .map { stack -> stack.lastOrNull { it !is MetricEditorRoute }?.shownIllnessId }
        .distinctUntilChanged()

    /** Nothing when the illness is open already, as its detail or in the editor. */
    override fun openIllness(illnessId: String) {
        openInPane(IllnessDetailRoute(illnessId)) { it.shownIllnessId == illnessId }
    }

    override fun openArchived(illnessId: String) {
        openInPane(openings.next(illnessId = illnessId)) { it.shownIllnessId == illnessId }
    }

    /** A second tap while the templates are on top does nothing, as "Add person" does, even queued with the first. */
    override fun addIllness() {
        openInPane(AddIllnessRoute) { it is AddIllnessRoute }
    }

    /** Pushes the editor over the templates, so Back returns to them; a second tap queued with it does nothing. */
    override fun addIllnessFromTemplate(templateKey: String) {
        navigator.navigateUnlessOnTop(openings.next(templateKey = templateKey)) { it is IllnessEditorRoute }
    }

    override fun addBlankIllness() {
        navigator.navigateUnlessOnTop(openings.next()) { it is IllnessEditorRoute }
    }

    override fun closeTemplates() {
        navigator.goBackFrom { it is AddIllnessRoute }
    }

    override fun openMetric(requestKey: String) {
        navigator.navigateUnlessOnTop(MetricEditorRoute(requestKey)) { it is MetricEditorRoute }
    }

    /** Covered by the check-in pane, it leaves once that closes (ADR 0004, amendment of 2026-12-20). */
    override fun closeMetric() {
        navigator.goBackFrom(leaving = { it is MetricEditorRoute }, alsoLeaving = { false }, waitsIfCovered = true)
    }

    override fun openThreshold(illnessId: String) {
        navigator.navigateUnlessOnTop(ThresholdRoute(illnessId)) { it is ThresholdRoute }
    }

    /**
     * After adding, the templates under the editor leave with it; a screen not opened from them stays. Covered by the
     * check-in pane, the editor leaves once that closes (ADR 0004, amendment of 2026-12-20).
     */
    override fun closeEditor(afterAdding: Boolean) {
        navigator.goBackFrom(
            leaving = { it is IllnessEditorRoute },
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

/**
 * Numbers each new illness editor so it is never equal to one still kept or still leaving: an equal route opened while
 * the last one's exit runs would be the old entry, with its discarded text (ADR 0004, amendment of 2026-12-20).
 */
private class EditorOpenings(private val navigator: AppNavigator) {
    /**
     * The number the next editor gets: past every editor opened through here, and past every editor in the stacks when
     * this was made, which is before a restored editor's ViewModel, as the editor needs the illnesses' navigation.
     */
    private var next = pastKept()

    /** A new editor's route, numbered past every other; called on the main thread, as the navigation's wishes are. */
    fun next(illnessId: String? = null, templateKey: String? = null): IllnessEditorRoute {
        val opening = maxOf(next, pastKept())
        next = opening + 1
        return IllnessEditorRoute(illnessId, templateKey, opening)
    }

    private fun pastKept(): Int =
        navigator.snapshot().stacks.flatten().filterIsInstance<IllnessEditorRoute>().maxOfOrNull { it.opening + 1 } ?: 0
}

/** The saved illness this route shows, or `null` for a new one and any other route. */
private val NavKey.shownIllnessId: String?
    get() = when (this) {
        is IllnessDetailRoute -> illnessId
        is IllnessEditorRoute -> illnessId
        else -> null
    }
