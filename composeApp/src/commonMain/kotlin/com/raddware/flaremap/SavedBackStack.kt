package com.raddware.flaremap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.SavedState
import androidx.savedstate.serialization.SavedStateConfiguration
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.checkin.api.checkInRoutes
import com.raddware.flaremap.feature.demo.api.demoRoutes
import com.raddware.flaremap.feature.demodetail.api.demoDetailRoutes
import com.raddware.flaremap.feature.flare.api.flareRoutes
import com.raddware.flaremap.feature.illnessdetail.api.illnessDetailRoutes
import com.raddware.flaremap.feature.illnesses.api.illnessesRoutes
import com.raddware.flaremap.feature.insights.api.insightsRoutes
import com.raddware.flaremap.feature.lock.api.lockRoutes
import com.raddware.flaremap.feature.meals.api.mealsRoutes
import com.raddware.flaremap.feature.onboarding.api.onboardingRoutes
import com.raddware.flaremap.feature.people.api.peopleRoutes
import com.raddware.flaremap.feature.reminders.api.remindersRoutes
import com.raddware.flaremap.feature.settings.api.settingsRoutes
import com.raddware.flaremap.feature.sleep.api.sleepRoutes
import com.raddware.flaremap.feature.today.api.todayRoutes
import com.raddware.flaremap.feature.treatments.api.treatmentsRoutes
import kotlinx.serialization.SerializationException
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * Every feature's routes, registered for the polymorphic serialization of `NavKey`, which iOS and desktop need
 * (ADR 0004). Each new feature adds its registration function here.
 */
internal val routeSerializers: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) {
        demoRoutes()
        demoDetailRoutes()
        todayRoutes()
        peopleRoutes()
        onboardingRoutes()
        illnessesRoutes()
        illnessDetailRoutes()
        checkInRoutes()
        mealsRoutes()
        sleepRoutes()
        treatmentsRoutes()
        flareRoutes()
        insightsRoutes()
        remindersRoutes()
        settingsRoutes()
        lockRoutes()
    }
}

/** The saved-state format with [routeSerializers], which the app always saves the back stack with. */
private val backStackConfiguration = SavedStateConfiguration { serializersModule = routeSerializers }

/**
 * The format for [serializers]: the app's own unless a test gives a module with its own routes (changed in C27, for
 * the owner to confirm, ADR 0004).
 */
private fun configurationOf(serializers: SerializersModule): SavedStateConfiguration =
    if (serializers === routeSerializers) {
        backStackConfiguration
    } else {
        SavedStateConfiguration { serializersModule = serializers }
    }

internal fun encodeBackStack(
    snapshot: NavigationSnapshot,
    serializers: SerializersModule = routeSerializers,
): SavedState = encodeToSavedState(NavigationSnapshot.serializer(), snapshot, configurationOf(serializers))

internal fun decodeBackStack(saved: SavedState, serializers: SerializersModule = routeSerializers): NavigationSnapshot =
    decodeFromSavedState(NavigationSnapshot.serializer(), saved, configurationOf(serializers))

/**
 * Why a saved back stack was not restored, named after the failure's type. The exception is not logged, because its
 * message can quote saved values (SEC-01).
 */
internal enum class SavedBackStackEvent : LogEvent {
    /** The format could not decode it: a route that is not registered, or a value of the wrong kind. */
    UnreadableSerialization,

    /**
     * Any other `IllegalArgumentException`: saved state's decoder throws one for a key it cannot find, and an empty
     * back stack fails `NavigationSnapshot`'s check with one.
     */
    UnreadableIllegalArgument,
}

/**
 * Saves the [navigator]'s back stack with the root's saved state and, when the root starts again from saved state,
 * restores it into the [navigator] before anything reads the stack (plan, D3). Compose it before the host. Saved state
 * comes back after Android recreates the activity or the process; iOS and desktop start cold (D3). A saved stack that
 * cannot be read is logged as a [SavedBackStackEvent] and not restored, so the [navigator] keeps the stack it has,
 * which at a cold start is the start route (owner, 2026-11-30).
 */
@Composable
internal fun SavedBackStack(
    navigator: Navigator,
    logger: AppLogger,
    serializers: SerializersModule = routeSerializers,
) {
    val saver = remember(navigator, logger, serializers) { backStackSaver(navigator, logger, serializers) }
    rememberSaveable(saver = saver) { navigator }
}

/** Saves the stack as it is at save time, not as it was when first composed. */
private fun backStackSaver(
    navigator: Navigator,
    logger: AppLogger,
    serializers: SerializersModule,
): Saver<Navigator, SavedState> = Saver(
    save = { encodeBackStack(it.snapshot(), serializers) },
    restore = { saved ->
        restoreBackStack(navigator, saved, logger, serializers)
        navigator
    },
)

/** Restores [saved] into [navigator], or logs why it cannot and leaves [navigator] as it is. */
internal fun restoreBackStack(
    navigator: Navigator,
    saved: SavedState,
    logger: AppLogger,
    serializers: SerializersModule = routeSerializers,
) {
    val snapshot = try {
        decodeBackStack(saved, serializers)
    } catch (_: SerializationException) {
        logger.warn(LogTag.Navigation, SavedBackStackEvent.UnreadableSerialization)
        return
    } catch (_: IllegalArgumentException) {
        // `SerializationException` is an `IllegalArgumentException` too; it is caught above.
        logger.warn(LogTag.Navigation, SavedBackStackEvent.UnreadableIllegalArgument)
        return
    }
    navigator.restore(snapshot)
}
