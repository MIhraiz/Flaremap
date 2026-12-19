package com.raddware.flaremap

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
 */
@Single
internal class AppIllnessesNavigation(private val navigator: AppNavigator) : IllnessesNavigation {
    /** The shown stack's top illness when it is a detail, otherwise `null`; this holds for `[list, d1, d2]` too. */
    override val openIllnessId: Flow<String?> = navigator.shownStackFlow
        .map { stack -> (stack.lastOrNull() as? IllnessDetailRoute)?.illnessId }
        .distinctUntilChanged()

    /** Replaces an open detail instead of pushing a second one, so Back returns to the list (proof slice L5). */
    override fun openIllness(illnessId: String) {
        navigator.navigateReplacing(IllnessDetailRoute(illnessId)) { it is IllnessDetailRoute }
    }

    override fun openArchived(illnessId: String) {
        navigator.navigate(IllnessEditorRoute(illnessId = illnessId))
    }

    /** A second tap while the templates are on top does nothing, as "Add person" does, even queued with the first. */
    override fun addIllness() {
        navigator.navigateUnlessOnTop(AddIllnessRoute) { it is AddIllnessRoute }
    }

    /** Pushes the editor over the templates, so Back returns to them; a second tap queued with it does nothing. */
    override fun addIllnessFromTemplate(templateKey: String) {
        navigator.navigateUnlessOnTop(IllnessEditorRoute(templateKey = templateKey)) { it is IllnessEditorRoute }
    }

    override fun addBlankIllness() {
        navigator.navigateUnlessOnTop(IllnessEditorRoute()) { it is IllnessEditorRoute }
    }

    override fun closeTemplates() {
        navigator.goBackFrom { it is AddIllnessRoute }
    }

    override fun openMetric(requestKey: String) {
        navigator.navigateUnlessOnTop(MetricEditorRoute(requestKey)) { it is MetricEditorRoute }
    }

    override fun closeMetric() {
        navigator.goBackFrom { it is MetricEditorRoute }
    }

    override fun openThreshold(illnessId: String) {
        navigator.navigateUnlessOnTop(ThresholdRoute(illnessId)) { it is ThresholdRoute }
    }

    /** After adding, the templates under the editor leave with it; a screen not opened from them stays. */
    override fun closeEditor(afterAdding: Boolean) {
        if (afterAdding) {
            navigator.goBackFrom(leaving = { it is IllnessEditorRoute }, alsoLeaving = { it is AddIllnessRoute })
        } else {
            navigator.goBackFrom { it is IllnessEditorRoute }
        }
    }
}
