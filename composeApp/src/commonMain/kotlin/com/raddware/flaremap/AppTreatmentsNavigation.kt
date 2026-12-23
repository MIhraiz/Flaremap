package com.raddware.flaremap

import com.raddware.flaremap.feature.treatments.api.AsNeededRoute
import com.raddware.flaremap.feature.treatments.api.TreatmentEditorRoute
import com.raddware.flaremap.feature.treatments.api.TreatmentsNavigation
import com.raddware.flaremap.feature.treatments.api.TreatmentsRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * Where the treatments screens' wishes lead; Koin binds it to [TreatmentsNavigation] (NAV-02, ADR 0005). As the
 * Illnesses list does, opening another treatment takes the place of the editor already open, so Back returns to the
 * list.
 */
@Single
internal class AppTreatmentsNavigation(private val navigator: AppNavigator) : TreatmentsNavigation {
    private val editors = EditorOpenings(navigator) { (it as? TreatmentEditorRoute)?.opening }
    private val logs = EditorOpenings(navigator) { (it as? AsNeededRoute)?.opening }

    override val openTreatmentId: Flow<String?> = navigator.shownStackFlow
        .map { stack -> (stack.lastOrNull() as? TreatmentEditorRoute)?.treatmentId }
        .distinctUntilChanged()

    override fun openTreatment(treatmentId: String) {
        openEditor(treatmentId)
    }

    override fun addTreatment() {
        openEditor(null)
    }

    override fun openAsNeeded(treatmentId: String) {
        navigator.navigateUnlessOnTop(AsNeededRoute(treatmentId, logs.next())) { it is AsNeededRoute }
    }

    override fun closeAsNeeded(opening: Int) {
        navigator.goBackFrom(
            leaving = { it is AsNeededRoute && it.opening == opening },
            alsoLeaving = { false },
            waitsIfCovered = true,
        )
    }

    override fun closeTreatments() {
        navigator.goBackFrom { it == TreatmentsRoute }
    }

    /** Nothing when the editor of that treatment, or a new one for `null`, is on top already. */
    private fun openEditor(treatmentId: String?) {
        navigator.navigateReplacing(
            TreatmentEditorRoute(treatmentId, editors.next()),
            replaceRun = true,
            unlessOnTop = { it is TreatmentEditorRoute && it.treatmentId == treatmentId },
        ) { it is TreatmentEditorRoute }
    }
}
