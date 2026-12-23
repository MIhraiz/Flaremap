package com.raddware.flaremap

import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.SavedState
import androidx.savedstate.serialization.SavedStateConfiguration
import androidx.savedstate.serialization.encodeToSavedState
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.illnessdetail.api.IllnessDetailRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import com.raddware.flaremap.feature.today.api.todayRoutes
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.SerializersModuleCollector
import kotlinx.serialization.modules.polymorphic
import kotlin.coroutines.CoroutineContext
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.fail

/**
 * Plan D3 and ADR 0004: the back stack goes through saved state with every route registered, and a new navigator
 * starts where the saved one was. Process death itself needs a device; here a second composition with a new
 * navigator and only the saved values stands in for it.
 */
class SavedBackStackTest {
    @Test
    fun everyRegisteredRouteIsInTheRoundTrip() {
        assertEquals(registeredRouteClasses(), everyRoute.map { it::class }.toSet())
    }

    @Test
    fun aBackStackOfEveryRouteComesBackFromSavedStateUnchanged() {
        val snapshot = NavigationSnapshot(listOf(everyRoute + everyRoute), nextOpening = 3)

        assertEquals(snapshot, decodeBackStack(encodeBackStack(snapshot)))
    }

    /** What an earlier version of the app saved, before the check-in's next number was kept with the stacks. */
    @Test
    fun aBackStackSavedWithoutANextNumberStartsAtZero() {
        val stacks = listOf(listOf<NavKey>(StartRoute))
        val format = SavedStateConfiguration { serializersModule = routeSerializers }
        val saved = encodeToSavedState(UncheckedStacks.serializer(), UncheckedStacks(stacks), format)

        assertEquals(NavigationSnapshot(stacks, nextOpening = 0), decodeBackStack(saved))
    }

    @Test
    fun aBackStackWithRouteArgumentsComesBackUnchangedWithTheModuleItIsSavedWith() {
        val stack = everyRoute + TestDetailRoute(itemId = "1") + TestDetailRoute(itemId = "2")
        val snapshot = NavigationSnapshot(listOf(stack))

        assertEquals(snapshot, decodeBackStack(encodeBackStack(snapshot, testRouteSerializers), testRouteSerializers))
    }

    @Test
    fun aRouteThatIsNotRegisteredCannotBeSaved() {
        assertFailsWith<SerializationException> {
            encodeBackStack(NavigationSnapshot(listOf(listOf(StartRoute, UnregisteredRoute))))
        }
    }

    @Test
    fun aNewNavigatorStartsOnTheSavedBackStackWithItsEntriesState() {
        val saved = savedAfter { navigator ->
            navigator.navigate(TestDetailRoute(itemId = "1"))
            waitForIdle()
            onNodeWithTag(DETAIL).performClick().assertTextEquals("1: 1")
            navigator.navigate(TestDetailRoute(itemId = "2"))
            waitForIdle()
        }

        runComposeUiTest {
            // Its main dispatcher runs only when told to: the stack is restored without it, before the host reads it.
            val main = TestCoroutineScheduler()
            val navigator = AppNavigator(TestAppDispatchers(main))
            show(navigator, saved)

            assertEquals(listOf(StartRoute, TestDetailRoute("1"), TestDetailRoute("2")), navigator.backStack)
            onNodeWithTag(DETAIL).assertTextEquals("2: 0")

            navigator.goBack()
            main.runCurrent()

            onNodeWithTag(DETAIL).assertTextEquals("1: 1")
        }
    }

    @Test
    fun theAppSavesAndRestoresItsOwnRoutesWithTheDefaultModule() {
        // No host: the stack may hold the start route twice, so the restored stack differs from a new navigator's.
        val first = AppNavigator(ImmediateDispatchers)
        first.navigate(StartRoute)
        val registry = SaveableStateRegistry(restoredValues = null) { true }
        var values: Map<String, List<Any?>> = emptyMap()
        runComposeUiTest {
            showSavingOnly(first, registry, RecordingLogger())
            runOnIdle { values = registry.performSave() }
        }
        val saved = values.values.flatten().filterIsInstance<SavedState>().single()
        assertEquals(NavigationSnapshot(listOf(listOf(StartRoute, StartRoute))), decodeBackStack(saved))

        val navigator = AppNavigator(ImmediateDispatchers)
        val logger = RecordingLogger()
        runComposeUiTest {
            showSavingOnly(navigator, SaveableStateRegistry(values) { true }, logger)
            waitForIdle()
        }

        assertEquals(listOf<NavKey>(StartRoute, StartRoute), navigator.backStack)
        assertEquals(emptyList(), logger.entries)
    }

    /** A restored back stack gives the list its open item before anything is tapped (ADR 0010, decision 1; L4). */
    @Test
    fun theRestoredBackStackGivesTheFirstOpenItem() = runTest {
        val stack = listOf(IllnessesRoute, IllnessDetailRoute(illnessId = "3"))
        val saved = encodeBackStack(NavigationSnapshot(listOf(stack)))
        val navigator = AppNavigator(ImmediateDispatchers)
        val logger = RecordingLogger()

        restoreBackStack(navigator, saved, logger)

        assertEquals("3", AppIllnessesNavigation(navigator).openIllnessId.first())
        assertEquals(emptyList(), logger.entries)
    }

    @Test
    fun theSameNavigatorKeepsItsBackStackWhenTheRootIsRecreated() {
        val navigator = AppNavigator(ImmediateDispatchers)
        val saved = savedAfter(navigator) {
            navigator.navigate(TestDetailRoute(itemId = "1"))
            waitForIdle()
        }

        runComposeUiTest {
            show(navigator, saved)

            assertEquals(listOf(StartRoute, TestDetailRoute("1")), navigator.backStack)
            onNodeWithTag(DETAIL).assertTextEquals("1: 0")
        }
    }

    @Test
    fun withNothingSavedTheNavigatorStartsAtItsRoot() = runComposeUiTest {
        val navigator = AppNavigator(ImmediateDispatchers)
        show(navigator, SaveableStateRegistry(restoredValues = null) { true })

        assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)
        onNodeWithTag(ROOT).assertTextEquals("root")
    }

    @Test
    fun aSavedBackStackThatCannotBeReadStartsAtTheRootAndIsLogged() {
        val unreadable = encodeToSavedState(NotABackStack.serializer(), NotABackStack(1))
        val saved = savedAfter(replaceBackStack = { unreadable }) { navigator ->
            navigator.navigate(TestDetailRoute(itemId = "1"))
            waitForIdle()
        }
        val logger = RecordingLogger()

        runComposeUiTest {
            val navigator = AppNavigator(ImmediateDispatchers)
            show(navigator, saved, logger)

            assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)
            onNodeWithTag(ROOT).assertTextEquals("root")
        }
        assertEquals(listOf(warning(SavedBackStackEvent.UnreadableIllegalArgument)), logger.entries)
    }

    @Test
    fun aSavedValueThatIsNotABackStackIsNotRestored() {
        assertNotRestored(
            encodeToSavedState(NotABackStack.serializer(), NotABackStack(1)),
            SavedBackStackEvent.UnreadableIllegalArgument,
        )
    }

    @Test
    fun aSavedBackStackWithARouteThatIsNotRegisteredIsNotRestored() {
        val withTheRoute = SavedStateConfiguration {
            serializersModule = SerializersModule {
                polymorphic(NavKey::class) {
                    todayRoutes()
                    subclass(UnregisteredRoute::class, UnregisteredRoute.serializer())
                }
            }
        }

        assertNotRestored(
            encodeToSavedState(
                NavigationSnapshot.serializer(),
                NavigationSnapshot(listOf(listOf(StartRoute, UnregisteredRoute))),
                withTheRoute,
            ),
            SavedBackStackEvent.UnreadableSerialization,
        )
    }

    /**
     * The demo's screens are gone (2026-12-20), but a device that updates may still have a stack saved with them. The
     * whole saved navigation is left out, the other tabs' stacks included, and the app starts on Today.
     */
    @Test
    fun aBackStackSavedWithTheDeletedDemoScreensStartsOnToday() {
        val detail = RetiredDetailRoute(itemId = "1")
        val savedByOlderVersions = listOf(
            savedWithTheDemo(listOf(RetiredListRoute)),
            savedWithTheDemo(listOf(RetiredListRoute, detail)),
            savedWithTheDemo(listOf(RetiredListRoute), listOf(IllnessesRoute, IllnessDetailRoute("2"))),
            savedWithTheDemo(listOf(StartRoute, detail)),
        )

        for (saved in savedByOlderVersions) {
            val navigator = AppNavigator(ImmediateDispatchers)
            val logger = RecordingLogger()

            restoreBackStack(navigator, saved, logger)

            assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)
            assertEquals(listOf(warning(SavedBackStackEvent.UnreadableSerialization)), logger.entries)
        }
    }

    @Test
    fun savedNavigationWithNoStackIsNotRestored() {
        assertNotRestored(unchecked(emptyList()), SavedBackStackEvent.UnreadableIllegalArgument)
    }

    @Test
    fun anEmptySavedBackStackIsNotRestored() {
        assertNotRestored(
            unchecked(listOf(listOf(StartRoute), emptyList())),
            SavedBackStackEvent.UnreadableIllegalArgument,
        )
    }

    @Test
    fun twoSavedStacksWithOneRootAreNotRestored() {
        assertNotRestored(
            unchecked(listOf(listOf(StartRoute), listOf(StartRoute, TestDetailRoute(itemId = "2")))),
            SavedBackStackEvent.UnreadableIllegalArgument,
        )
    }

    @Test
    fun severalSavedStacksComeBackInOrder() {
        val snapshot = NavigationSnapshot(
            listOf(listOf(TestDetailRoute(itemId = "a")), listOf(StartRoute), listOf(TestDetailRoute(itemId = "b"))),
        )
        val navigator = AppNavigator(ImmediateDispatchers)
        val saved = encodeBackStack(snapshot, testRouteSerializers)

        restoreBackStack(navigator, saved, RecordingLogger(), testRouteSerializers)

        assertEquals(snapshot, navigator.snapshot())
        assertEquals(snapshot.stacks.flatten(), navigator.backStack)
    }

    /** Saved state shaped like saved back stacks holding [stacks], which `NavigationSnapshot` would not accept. */
    private fun unchecked(stacks: List<List<NavKey>>): SavedState = encodeToSavedState(
        UncheckedStacks.serializer(),
        UncheckedStacks(stacks),
        SavedStateConfiguration { serializersModule = testRouteSerializers },
    )

    /** [saved] leaves a navigator on its detail where it is, and one warning without the exception is logged. */
    private fun assertNotRestored(saved: SavedState, event: SavedBackStackEvent) {
        val navigator = AppNavigator(ImmediateDispatchers)
        navigator.navigate(TestDetailRoute(itemId = "1"))
        val logger = RecordingLogger()

        restoreBackStack(navigator, saved, logger, testRouteSerializers)

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1")), navigator.backStack)
        assertEquals(listOf(warning(event)), logger.entries)
    }

    private fun warning(event: SavedBackStackEvent) =
        RecordingLogger.Entry(RecordingLogger.Level.Warn, LogTag.Navigation, event, cause = null)

    /**
     * Shows the root with [navigator] and runs [steps]; then saves the root's state as the platform would and returns
     * a registry that holds only what was saved, for the next start, with the saved back stack replaced by
     * [replaceBackStack].
     */
    private fun savedAfter(
        navigator: AppNavigator = AppNavigator(ImmediateDispatchers),
        replaceBackStack: (SavedState) -> SavedState = { it },
        steps: ComposeUiTest.(AppNavigator) -> Unit,
    ): SaveableStateRegistry {
        var restored = SaveableStateRegistry(restoredValues = null) { true }
        runComposeUiTest {
            val registry = SaveableStateRegistry(restoredValues = null) { true }
            show(navigator, registry)
            steps(navigator)
            runOnIdle {
                val values = registry.performSave().mapValues { (_, values) ->
                    values.map { value ->
                        val isBackStack = value is SavedState && value.isBackStack(testRouteSerializers)
                        if (isBackStack) replaceBackStack(value) else value
                    }
                }
                restored = SaveableStateRegistry(values) { true }
            }
        }
        return restored
    }

    /**
     * Only the root's saving, with the app's own module. One function for both compositions, so their saved values
     * have the same keys.
     */
    private fun ComposeUiTest.showSavingOnly(
        navigator: AppNavigator,
        registry: SaveableStateRegistry,
        logger: AppLogger,
    ) {
        setContent {
            CompositionLocalProvider(LocalSaveableStateRegistry provides registry) {
                SavedBackStack(navigator, logger)
            }
        }
    }

    /** The app root's saving and host, as `App` composes them, with entries that need no Koin. */
    private fun ComposeUiTest.show(
        navigator: AppNavigator,
        registry: SaveableStateRegistry,
        logger: AppLogger = RecordingLogger(),
    ) {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            CompositionLocalProvider(
                LocalSaveableStateRegistry provides registry,
                LocalViewModelStoreOwner provides owner,
            ) {
                SavedBackStack(navigator, logger, testRouteSerializers)
                AppTheme(darkTheme = false, reducedMotion = true) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppNavHost(navigator = navigator, goBackFrom = navigator::goBackFrom) {
                            entry<TodayRoute> { BasicText("root", Modifier.testTag(ROOT)) }
                            entry<TestDetailRoute> { route ->
                                var taps by rememberSaveable { mutableIntStateOf(0) }
                                BasicText("${route.itemId}: $taps", Modifier.testTag(DETAIL).clickable { taps++ })
                            }
                        }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalSerializationApi::class)
    private fun registeredRouteClasses(): Set<KClass<*>> {
        val routes = mutableSetOf<KClass<*>>()
        routeSerializers.dumpTo(
            object : SerializersModuleCollector {
                override fun <Base : Any, Sub : Base> polymorphic(
                    baseClass: KClass<Base>,
                    actualClass: KClass<Sub>,
                    actualSerializer: KSerializer<Sub>,
                ) {
                    assertEquals<KClass<*>>(NavKey::class, baseClass, "Only routes are registered")
                    routes += actualClass
                }

                override fun <T : Any> contextual(
                    kClass: KClass<T>,
                    provider: (typeArgumentsSerializers: List<KSerializer<*>>) -> KSerializer<*>,
                ) {
                    fail("Only routes are registered, not a contextual serializer for $kClass")
                }

                override fun <Base : Any> polymorphicDefaultSerializer(
                    baseClass: KClass<Base>,
                    defaultSerializerProvider: (value: Base) -> SerializationStrategy<Base>?,
                ) {
                    fail("A route without a registration must fail, not fall back to a default for $baseClass")
                }

                override fun <Base : Any> polymorphicDefaultDeserializer(
                    baseClass: KClass<Base>,
                    defaultDeserializerProvider: (className: String?) -> DeserializationStrategy<Base>?,
                ) {
                    fail("A route without a registration must fail, not fall back to a default for $baseClass")
                }
            },
        )
        return routes
    }

    private companion object {
        const val ROOT = "root"
        const val DETAIL = "detail"
    }
}

/** A route no feature registers. */
@Serializable
private data object UnregisteredRoute : NavKey

/** Saved state that is not a back stack: it has no `stacks`. */
@Serializable
private data class NotABackStack(val other: Int)

/** Saved state shaped like saved back stacks, with whatever stacks a test gives, checked by nothing. */
@Serializable
private data class UncheckedStacks(val stacks: List<List<NavKey>>)

/** Runs each block at once, on the calling thread, which is the test's UI thread here. */
private object ImmediateDispatchers : AppDispatchers {
    private val immediate = object : CoroutineDispatcher() {
        override fun dispatch(context: CoroutineContext, block: Runnable) {
            block.run()
        }
    }
    override val main: CoroutineDispatcher = immediate
    override val default: CoroutineDispatcher = immediate
    override val io: CoroutineDispatcher = immediate
}
