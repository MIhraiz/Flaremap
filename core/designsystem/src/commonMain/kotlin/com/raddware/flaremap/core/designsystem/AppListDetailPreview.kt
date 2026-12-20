package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.IntSize
import androidx.navigation3.runtime.NavEntry

/** The window [AppListDetailPreview] draws; a preview of it asks for a frame of the same size. */
private const val PREVIEW_WIDTH_DP = 1000
private const val PREVIEW_HEIGHT_DP = 800

/**
 * Draws [list] and [detail] in the panes the app's list-detail scene gives them in a 1000 by 800dp window, in [config]
 * as [AppPreview] does, for a preview of a screen beside its list (UI-07). It has no navigation and no rail.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
public fun AppListDetailPreview(config: PreviewConfig, list: @Composable () -> Unit, detail: @Composable () -> Unit) {
    val pixels = LocalDensity.current.density
    val window = remember(pixels) { PreviewWindow(pixels) }
    CompositionLocalProvider(LocalWindowInfo provides window) {
        AppPreview(config) {
            AppWindowSizeProvider(currentAppWindowSize()) {
                ListDetailPanes(
                    list = NavEntry("list") { list() },
                    detail = NavEntry("detail") { detail() },
                    directive = calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2()),
                )
            }
        }
    }
}

/** A window of the preview's size at [density] pixels for each dp. */
private class PreviewWindow(density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize =
        IntSize((PREVIEW_WIDTH_DP * density).toInt(), (PREVIEW_HEIGHT_DP * density).toInt())
}
