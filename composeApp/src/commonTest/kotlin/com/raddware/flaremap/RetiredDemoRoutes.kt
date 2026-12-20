package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.SavedState
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * The demo list's route under the name it was saved with. The demo was deleted on 2026-12-20, but a device that
 * updates may still hold a back stack that names it. No feature registers it any more.
 */
@Serializable
@SerialName("com.raddware.flaremap.feature.demo.api.DemoListRoute")
internal data object RetiredListRoute : NavKey

/** The demo detail's route, the same way. */
@Serializable
@SerialName("com.raddware.flaremap.feature.demodetail.api.DemoDetailRoute")
internal data class RetiredDetailRoute(val itemId: String) : NavKey

/** The app's routes as the last version with the demo registered them. */
private val retiredRouteSerializers: SerializersModule = SerializersModule {
    include(routeSerializers)
    polymorphic(NavKey::class) {
        subclass(RetiredListRoute::class, RetiredListRoute.serializer())
        subclass(RetiredDetailRoute::class, RetiredDetailRoute.serializer())
    }
}

/** [stacks] as the last version with the demo saved them. */
internal fun savedWithTheDemo(vararg stacks: List<NavKey>): SavedState =
    encodeBackStack(NavigationSnapshot(stacks.toList()), retiredRouteSerializers)

/**
 * Whether this saved value is a back stack of [serializers]' routes. The same two failures that `restoreBackStack`
 * handles; any other throw fails the test.
 */
internal fun SavedState.isBackStack(serializers: SerializersModule = routeSerializers): Boolean = try {
    decodeBackStack(this, serializers)
    true
} catch (_: SerializationException) {
    false
} catch (_: IllegalArgumentException) {
    // `SerializationException` is an `IllegalArgumentException` too; it is caught above.
    false
}
