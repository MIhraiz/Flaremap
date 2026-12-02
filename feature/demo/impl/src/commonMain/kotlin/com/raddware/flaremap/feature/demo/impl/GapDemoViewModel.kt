package com.raddware.flaremap.feature.demo.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.demo.impl.candidate.ApplicationScope
import com.raddware.flaremap.feature.demo.impl.gap.GapLab
import com.raddware.flaremap.feature.demo.impl.gap.GapMode
import com.raddware.flaremap.feature.demo.impl.gap.GapSetup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/**
 * Hosts the gap demo's lab (plan, section 13) on the main dispatcher, under this ViewModel's scope, so the lab and its
 * Store end with the entry (NAV-05). A switch closes the lab and builds a new one with the new [GapSetup]. Before the
 * gate there is no Store in `core:mvi`, so this ViewModel turns intents into lab calls itself, as the placeholder did.
 */
@KoinViewModel
internal class GapDemoViewModel(
    private val dispatchers: AppDispatchers,
    private val applicationScope: ApplicationScope,
) : ViewModel() {
    private val _state = MutableStateFlow(GapDemoState())
    val state: StateFlow<GapDemoState> = _state.asStateFlow()

    private var reading: Job? = null
    private var lab: GapLab = open(_state.value.setup)

    fun onIntent(intent: GapDemoIntent) {
        when (intent) {
            is GapDemoIntent.SetCandidate ->
                rebuild(_state.value.setup.copy(mode = if (intent.isOn) GapMode.Candidate else GapMode.Sketch))

            is GapDemoIntent.SetFailFast -> rebuild(_state.value.setup.copy(failFast = intent.isOn))

            is GapDemoIntent.Run -> lab.run(intent.case)

            GapDemoIntent.Leave -> lab.leave()

            GapDemoIntent.SendTick -> lab.sendTick()

            GapDemoIntent.AcknowledgeUndo -> lab.acknowledgeUndo()

            GapDemoIntent.Restart -> rebuild(_state.value.setup)
        }
    }

    private fun rebuild(setup: GapSetup) {
        lab.close()
        _state.update { it.copy(setup = setup) }
        lab = open(setup)
    }

    private fun open(setup: GapSetup): GapLab {
        val opened = GapLab(setup, CoroutineScope(viewModelScope.coroutineContext + dispatchers.main), applicationScope)
        reading?.cancel()
        reading = viewModelScope.launch(dispatchers.main) {
            opened.report.collect { report ->
                _state.update { current ->
                    val started = current.phase is ScreenPhase.Content || report.phase is ScreenPhase.Content
                    current.copy(
                        phase = if (started) ScreenPhase.Content() else report.phase,
                        setup = setup,
                        cards = gapCards(report),
                    )
                }
            }
        }
        return opened
    }
}
