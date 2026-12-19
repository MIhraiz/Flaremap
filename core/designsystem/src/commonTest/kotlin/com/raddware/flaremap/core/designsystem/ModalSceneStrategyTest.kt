package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val COMPACT_DP = 400
private const val EXPANDED_DP = 1000

/** Which scene a form and the screens get at each window size (DS2; ADR 0004, DS2 amendment). */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
class ModalSceneStrategyTest {
    private val screen = NavEntry("screen") {}
    private val form = NavEntry("form", metadata = AppModalRole.form()) {}
    private val dialogForm = NavEntry("dialog-form", metadata = AppModalRole.dialog()) {}
    private val menu = NavEntry("menu", metadata = AppModalRole.menu()) {}

    @Test
    fun compactAndMediumPutTheFormOverTheScreen() {
        for (size in listOf(AppWindowSize.Compact, AppWindowSize.Medium)) {
            val scene = assertIs<OverlayScene<String>>(modalSceneOf(size, screen, form), "$size")

            assertEquals(listOf(form), scene.entries, "$size")
            assertEquals(listOf(screen), scene.overlaidEntries, "$size: the screen stays under it")
            assertEquals(listOf(screen), scene.previousEntries, "$size: back closes the form")
        }
    }

    @Test
    fun theSheetAndTheDialogHaveDifferentKeys() {
        // NavDisplay keeps one overlay per key, so the same key would keep the sheet when the window widens.
        val sheet = assertNotNull(modalSceneOf(AppWindowSize.Compact, screen, form))
        val dialog = assertNotNull(modalSceneOf(AppWindowSize.Medium, screen, form))

        assertNotEquals(sheet.key, dialog.key)
        assertEquals(sheet, modalSceneOf(AppWindowSize.Compact, screen, form), "Equal for the same entries")
    }

    @Test
    fun expandedAndLargeLeaveTheFormToThePane() {
        for (size in listOf(AppWindowSize.Expanded, AppWindowSize.Large)) {
            assertNull(modalSceneOf(size, screen, form), "$size")

            val scene = assertNotNull(singleSceneOf(size, screen, form))
            assertEquals(listOf(screen, form), scene.entries, "$size: the screen and its pane")
            assertEquals(screen.contentKey.toString(), scene.key, "$size: the screen's own key")
            assertEquals(listOf(screen), scene.previousEntries, "$size: back closes the pane")
        }
    }

    /** Owner, 2026-12-19 (S850): a sheet in a compact window, the 560dp dialog in every other, never the pane. */
    @Test
    fun aDialogFormIsASheetAtCompactAndADialogFromMediumUp() {
        val sheetForm = assertNotNull(modalSceneOf(AppWindowSize.Compact, screen, form))
        val mediumForm = assertNotNull(modalSceneOf(AppWindowSize.Medium, screen, form))
        val scenes = AppWindowSize.entries.associateWith { size ->
            assertIs<OverlayScene<String>>(modalSceneOf(size, screen, dialogForm), "$size").also { scene ->
                assertEquals(listOf(dialogForm), scene.entries, "$size")
                assertEquals(listOf(screen), scene.overlaidEntries, "$size: the screen stays whole under it")
                assertEquals(listOf(screen), scene.previousEntries, "$size: back closes it")
            }
        }

        assertEquals(sheetForm::class, scenes.getValue(AppWindowSize.Compact)::class, "the form's sheet")
        val wide = scenes - AppWindowSize.Compact
        assertEquals(setOf(mediumForm::class), wide.values.map { it::class }.toSet(), "the form's dialog")
        assertEquals(1, wide.values.map { it.key }.distinct().size, "one dialog through the larger sizes")
        assertNotEquals(scenes.getValue(AppWindowSize.Compact).key, wide.values.first().key)
    }

    @Test
    fun aDialogFormNeverGoesToTheSupportingPane() {
        for (size in listOf(AppWindowSize.Expanded, AppWindowSize.Large)) {
            assertEquals(listOf(dialogForm), assertNotNull(singleSceneOf(size, screen, dialogForm)).entries, "$size")
        }
    }

    @Test
    fun openingThePaneKeepsTheScreensScene() {
        val alone = assertNotNull(singleSceneOf(AppWindowSize.Expanded, screen))

        assertEquals(alone.key, assertNotNull(singleSceneOf(AppWindowSize.Expanded, screen, form)).key)
    }

    @Test
    fun aScreenHasOneSceneKeyAtEverySize() {
        val keys = AppWindowSize.entries.map { assertNotNull(singleSceneOf(it, screen)).key }

        assertEquals(listOf(screen.contentKey.toString()), keys.distinct(), "The screen's content key")
    }

    @Test
    fun aFormAloneIsAScreen() {
        for (size in AppWindowSize.entries) {
            assertNull(modalSceneOf(size, form), "$size: no overlay without a screen under it")
            assertEquals(listOf(form), assertNotNull(singleSceneOf(size, form)).entries, "$size")
        }
    }

    @Test
    fun aScreenOnTopIsNotAForm() {
        assertNull(modalSceneOf(AppWindowSize.Compact, form, screen))
        assertEquals(listOf(screen), assertNotNull(singleSceneOf(AppWindowSize.Expanded, form, screen)).entries)
    }

    @Test
    fun theAppsStrategiesComeInTheirOrderAndTheFirstSceneWins() = runComposeUiTest {
        val list = NavEntry("list", metadata = AppPaneRole.list()) {}
        val dialog = NavEntry("dialog", metadata = DialogSceneStrategy.dialog()) {}
        var width by mutableStateOf(EXPANDED_DP)
        var strategies: List<SceneStrategy<String>> = emptyList()
        setContent {
            CompositionLocalProvider(LocalWindowInfo provides FixedWindow(width, density.density)) {
                AppWindowSizeProvider(currentAppWindowSize()) { strategies = rememberAppSceneStrategies() }
            }
        }
        waitForIdle()

        assertEquals(
            listOf(
                DialogSceneStrategy::class,
                AppModalSceneStrategy::class,
                AppListDetailSceneStrategy::class,
                AppSinglePaneSceneStrategy::class,
            ),
            strategies.map { it::class },
        )
        val besideList = assertNotNull(firstScene(strategies, list, form))
        assertEquals(listOf(list, form), besideList.entries, "Expanded: the list-detail scene takes the form's pane")
        assertTrue(besideList.key.toString().startsWith("list-detail:"))
        assertEquals(listOf(screen, form), assertNotNull(firstScene(strategies, screen, form)).entries)
        assertIs<OverlayScene<String>>(firstScene(strategies, screen, dialog), "A dialog entry before anything else")

        width = COMPACT_DP
        waitForIdle()
        assertIs<OverlayScene<String>>(firstScene(strategies, list, form), "Compact: the sheet before the screens")
        assertEquals(listOf(form), assertNotNull(firstScene(strategies, list, form)).entries)
    }

    @Test
    fun aMenuIsASheetAtCompactAndAMenuFromMediumUp() {
        val sheet = assertIs<OverlayScene<String>>(modalSceneOf(AppWindowSize.Compact, screen, menu))
        assertEquals(listOf(menu), sheet.entries)
        assertEquals(listOf(screen), sheet.overlaidEntries, "The screen stays under it")
        assertEquals(listOf(screen), sheet.previousEntries, "Back closes the menu")

        val menuKeys = listOf(AppWindowSize.Medium, AppWindowSize.Expanded, AppWindowSize.Large).map { size ->
            val scene = assertIs<OverlayScene<String>>(modalSceneOf(size, screen, menu), "$size")
            assertEquals(listOf(menu), scene.entries, "$size")
            assertEquals(listOf(screen), scene.overlaidEntries, "$size: the screen stays under it")
            assertEquals(listOf(screen), scene.previousEntries, "$size: back closes the menu")
            assertNotEquals(sheet::class, scene::class, "$size: not the sheet")
            assertEquals(scene, modalSceneOf(size, screen, menu), "$size: equal for the same entries")
            scene.key
        }
        assertEquals(1, menuKeys.distinct().size, "One menu key from Medium up: $menuKeys")
        assertNotEquals(sheet.key, menuKeys.first(), "The sheet and the menu have different keys")
    }

    @Test
    fun aMenusKeysDifferFromAFormsWithTheSameContentKey() {
        val sameKeyForm = NavEntry("menu", metadata = AppModalRole.form()) {}
        val menuSheet = assertNotNull(modalSceneOf(AppWindowSize.Compact, screen, menu)).key
        val formSheet = assertNotNull(modalSceneOf(AppWindowSize.Compact, screen, sameKeyForm)).key
        val menuScene = assertNotNull(modalSceneOf(AppWindowSize.Medium, screen, menu)).key
        val formDialog = assertNotNull(modalSceneOf(AppWindowSize.Medium, screen, sameKeyForm)).key

        assertEquals(4, listOf(menuSheet, formSheet, menuScene, formDialog).distinct().size)
    }

    @Test
    fun aMenuNeverGoesToTheSupportingPane() {
        for (size in listOf(AppWindowSize.Expanded, AppWindowSize.Large)) {
            val scene = assertNotNull(singleSceneOf(size, screen, menu), "$size")
            assertEquals(listOf(menu), scene.entries, "$size: the single-pane scene shows only the top entry")
        }
    }

    @Test
    fun aMenuAloneIsAScreen() {
        for (size in AppWindowSize.entries) {
            assertNull(modalSceneOf(size, menu), "$size: no overlay without a screen under it")
        }
    }

    @Test
    fun theRolesAreReadFromTheMetadata() {
        assertTrue(AppModalRole.isMenu(AppModalRole.menu()))
        assertTrue(AppModalRole.isMenu(AppModalRole.menu(AppMenuAnchor.PersonAvatar)))
        assertTrue(!AppModalRole.isMenu(AppModalRole.form()) && !AppModalRole.isForm(AppModalRole.menu()))
        assertTrue(AppModalRole.isForm(AppModalRole.form()) && AppModalRole.isForm(AppModalRole.dialog()))
        assertTrue(!AppModalRole.isMenu(AppModalRole.dialog()))
        assertEquals(
            AppMenuAnchor.PersonAvatar,
            NavEntry("m", metadata = AppModalRole.menu(AppMenuAnchor.PersonAvatar)) {}.menuAnchor(),
        )
        assertNull(menu.menuAnchor())
    }

    private fun firstScene(strategies: List<SceneStrategy<String>>, vararg entries: NavEntry<String>): Scene<String>? =
        strategies.firstNotNullOfOrNull { with(it) { SceneStrategyScope<String>().calculateScene(entries.toList()) } }

    private fun modalSceneOf(size: AppWindowSize, vararg entries: NavEntry<String>): Scene<String>? =
        with(AppModalSceneStrategy<String>(size)) { SceneStrategyScope<String>().calculateScene(entries.toList()) }

    private fun singleSceneOf(size: AppWindowSize, vararg entries: NavEntry<String>): Scene<String>? =
        with(AppSinglePaneSceneStrategy<String>(size, PaneScaffoldDirective.Default)) {
            SceneStrategyScope<String>().calculateScene(entries.toList())
        }
}
