package com.raddware.flaremap.feature.illnesses.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppModalRole
import com.raddware.flaremap.core.designsystem.AppPaneRole
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute
import com.raddware.flaremap.feature.illnesses.api.ThresholdRoute
import com.raddware.flaremap.feature.illnesses.impl.editor.IllnessEditorScreen
import com.raddware.flaremap.feature.illnesses.impl.editor.IllnessEditorViewModel
import com.raddware.flaremap.feature.illnesses.impl.list.IllnessesPlaceholder
import com.raddware.flaremap.feature.illnesses.impl.list.IllnessesScreen
import com.raddware.flaremap.feature.illnesses.impl.list.IllnessesViewModel
import com.raddware.flaremap.feature.illnesses.impl.list.SendIllnessesNotice
import com.raddware.flaremap.feature.illnesses.impl.metric.MetricEditorScreen
import com.raddware.flaremap.feature.illnesses.impl.metric.MetricEditorViewModel
import com.raddware.flaremap.feature.illnesses.impl.templates.SendTemplatesNotice
import com.raddware.flaremap.feature.illnesses.impl.templates.TemplatesScreen
import com.raddware.flaremap.feature.illnesses.impl.templates.TemplatesViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). The list is the list pane. On a wide window
 * an illness's detail, the templates or the illness editor is beside it; on any other these are full screens (owner,
 * 2026-12-19, S991).
 */
public fun EntryProviderScope<NavKey>.illnessesEntries() {
    entry<IllnessesRoute>(metadata = AppPaneRole.list { IllnessesPlaceholder() }) { IllnessesEntry() }
    entry<AddIllnessRoute>(metadata = AppPaneRole.detail()) { TemplatesEntry() }
    entry<IllnessEditorRoute>(metadata = AppPaneRole.detail()) { route -> IllnessEditorEntry(route) }
    entry<MetricEditorRoute>(metadata = AppModalRole.dialog()) { route -> MetricEditorEntry(route) }
    entry<ThresholdRoute> { NotBuiltYet() }
}

/**
 * The list's entry wrapper (DI-02, MVI-14): it owns the ViewModel, shows the screen with its State and sends the list's
 * notice as a toast. The list has no Effect type; its notices are State until sent (MVI-10).
 */
@Composable
private fun IllnessesEntry() {
    val viewModel = koinViewModel<IllnessesViewModel>()
    val state by viewModel.state.collectAsState()
    SendIllnessesNotice(state.notice, viewModel.toasts, viewModel::dispatch)
    IllnessesScreen(state = state, onIntent = viewModel::dispatch)
}

/**
 * The templates' entry wrapper (DI-02, MVI-14): it owns the ViewModel, shows the screen with its State and sends the
 * screen's notice as a toast. The screen has no Effect type; its notice is State until sent (MVI-10).
 */
@Composable
private fun TemplatesEntry() {
    val viewModel = koinViewModel<TemplatesViewModel>()
    val state by viewModel.state.collectAsState()
    SendTemplatesNotice(state.notice, viewModel.toasts, viewModel::dispatch)
    TemplatesScreen(state = state, onIntent = viewModel::dispatch)
}

/**
 * The illness editor's entry wrapper (DI-02, MVI-14): it owns the ViewModel for the route's illness, template or blank
 * form and shows the screen with its State: a pane or a full screen and never a modal, so the metric editor is the only
 * one (owner, 2026-12-19, S850, S991). It sends no toast: the editor's errors are banners in the form.
 */
@Composable
private fun IllnessEditorEntry(route: IllnessEditorRoute) {
    val viewModel = koinViewModel<IllnessEditorViewModel> { parametersOf(route) }
    val state by viewModel.state.collectAsState()
    IllnessEditorScreen(state = state, onIntent = viewModel::send)
}

/**
 * The metric editor's entry wrapper (DI-02, MVI-14): it owns the ViewModel for the route's request and shows the form
 * with its State. The entry is a modal over the illness editor, a bottom sheet in a compact window and a 560dp dialog
 * in any other (owner, 2026-12-19, S850).
 */
@Composable
private fun MetricEditorEntry(route: MetricEditorRoute) {
    val viewModel = koinViewModel<MetricEditorViewModel> { parametersOf(route) }
    val state by viewModel.state.collectAsState()
    MetricEditorScreen(state = state, onIntent = viewModel::send)
}

/**
 * Blank until the flare threshold's screen lands (P1 plan, section 7.7), which the illness editor opens (owner,
 * 2026-12-18, S801).
 */
@Composable
private fun NotBuiltYet() {
    AppScaffold {}
}
