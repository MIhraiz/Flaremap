package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategyScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Which entries make the list-detail scene, its key and its previous entries (ADR 0004, "Detail pane motion"). */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
class AppListDetailSceneStrategyTest {
    private val twoPanes = PaneScaffoldDirective.Default.copy(maxHorizontalPartitions = 2)

    @Test
    fun aListAloneIsAScene() {
        val list = list("a")

        val scene = assertNotNull(sceneOf(list))

        assertEquals(listOf(list), scene.entries)
    }

    @Test
    fun aListWithItsDetailShowsBoth() {
        val list = list("a")
        val detail = detail("a1")

        val scene = assertNotNull(sceneOf(list, detail))

        assertEquals(listOf(list, detail), scene.entries)
    }

    @Test
    fun aListHasOneKeyWithAndWithoutItsDetail() {
        val list = list("a")

        assertEquals(assertNotNull(sceneOf(list)).key, assertNotNull(sceneOf(list, detail("a1"))).key)
    }

    @Test
    fun twoListsHaveTwoKeys() {
        assertNotEquals(assertNotNull(sceneOf(list("a"))).key, assertNotNull(sceneOf(list("b"))).key)
    }

    @Test
    fun aDetailOverADetailReplacesIt() {
        val list = list("a")
        val first = detail("a1")
        val second = detail("a2")

        val scene = assertNotNull(sceneOf(list, first, second))

        assertEquals(listOf(list, second), scene.entries)
        assertEquals(first, scene.previousEntries.last())
    }

    @Test
    fun backClosesTheTopEntry() {
        val stack = listOf(other("root"), list("a"), detail("a1"))

        assertEquals(stack.dropLast(1), assertNotNull(sceneOf(*stack.toTypedArray())).previousEntries)
    }

    @Test
    fun anEntryWithoutARoleBelowTheListStaysOutOfTheScene() {
        val list = list("a")
        val detail = detail("a1")

        val scene = assertNotNull(sceneOf(other("root"), list, detail))

        assertEquals(listOf(list, detail), scene.entries)
    }

    @Test
    fun onePartitionGivesNoScene() {
        assertNull(sceneOf(list("a"), detail("a1"), directive = PaneScaffoldDirective.Default))
    }

    @Test
    fun aTopEntryWithoutARoleGivesNoScene() {
        assertNull(sceneOf(list("a"), detail("a1"), other("settings")))
    }

    @Test
    fun aDetailWithoutAListUnderItGivesNoScene() {
        assertNull(sceneOf(detail("a1")))
        assertNull(sceneOf(list("a"), other("settings"), detail("a1")))
    }

    @Test
    fun aDetailOfAnEarlierListIsNotPairedWithALaterList() {
        val later = list("b")

        val scene = assertNotNull(sceneOf(list("a"), detail("a1"), later))

        assertEquals(listOf(later), scene.entries)
    }

    @Test
    fun aFormOnTopLeavesTheTopRoleEntryBesideThePane() {
        val list = list("a")
        val detail = detail("a1")
        val form = form()

        val scene = assertNotNull(sceneOf(list, detail, form))

        assertEquals(listOf(detail, form), scene.entries, "The detail alone, with the form in the pane (S97)")
        assertEquals(listOf(list, detail), scene.previousEntries, "Back closes the form")
        assertEquals(assertNotNull(sceneOf(list, detail)).key, scene.key, "The scene keeps its key")
    }

    @Test
    fun aFormOverAListLeavesTheListBesideThePane() {
        val list = list("a")
        val form = form()

        assertEquals(listOf(list, form), assertNotNull(sceneOf(list, form)).entries)
    }

    @Test
    fun aFormOverAScreenWithoutARoleGivesNoScene() {
        assertNull(sceneOf(list("a"), other("settings"), form()))
    }

    private fun sceneOf(
        vararg entries: NavEntry<String>,
        directive: PaneScaffoldDirective = twoPanes,
    ): Scene<String>? = with(AppListDetailSceneStrategy<String>(directive)) {
        SceneStrategyScope<String>().calculateScene(entries.toList())
    }

    private fun list(id: String) = NavEntry(id, metadata = AppPaneRole.list()) {}

    private fun detail(id: String) = NavEntry(id, metadata = AppPaneRole.detail()) {}

    private fun other(id: String) = NavEntry(id) {}

    private fun form() = NavEntry("form", metadata = AppModalRole.form()) {}
}
