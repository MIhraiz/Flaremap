package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/**
 * Host side of the back (ADR 0004, amendment of 2026-12-14): wraps `NavDisplay`, so a back that would pop an entry asks
 * that entry's [AppBackInterceptor] first when it has an enabled one. [topContentKey] gives the content key of the
 * entry a back would pop, read at each back; [pop] pops that entry. [content] gets the decorator to put in
 * `entryDecorators`, which binds each entry's interceptor to the entry's content key, and the `onBack` to give
 * `NavDisplay`.
 *
 * Every back ends in one keyed function: a back for an entry that is no longer on top does nothing; an entry with an
 * enabled interceptor is asked and nothing is popped; otherwise [pop] runs. The system Back, a completed back gesture
 * and Escape name the top; a form scene's scrim, tap outside and sheet drag name the scene's own form. While the top
 * entry intercepts, a back gesture is kept from `NavDisplay`, so no pop is previewed that will not happen: the screen
 * stays still and is asked when the gesture completes. The same holds while [previewsPop] is false: the app says the
 * pop would not simply happen, and [pop] is still what runs.
 */
@Composable
public fun <T : Any> AppBackInterceptionHost(
    topContentKey: () -> Any,
    pop: () -> Unit,
    previewsPop: () -> Boolean = { true },
    content: @Composable (entryDecorator: NavEntryDecorator<T>, onBack: () -> Unit) -> Unit,
) {
    val currentTop by rememberUpdatedState(topContentKey)
    val currentPop by rememberUpdatedState(pop)
    val interception = remember { AppBackInterception(topContentKey = { currentTop() }, pop = { currentPop() }) }
    val decorator = remember(interception) {
        NavEntryDecorator<T>(onPop = interception::forget) { entry ->
            val scope = remember(entry.contentKey) { AppBackScope(interception, entry.contentKey) }
            CompositionLocalProvider(LocalAppBackInterception provides scope) { entry.Content() }
        }
    }
    val onBack = remember(interception) { { interception.back(interception.topContentKey()) } }
    val hostScope = remember(interception) { AppBackScope(interception, contentKey = null) }
    CompositionLocalProvider(LocalAppBackInterception provides hostScope) { content(decorator, onBack) }
    // Composed after `NavDisplay`, so it is the newer handler: it takes a gesture only while the top entry would ask.
    // It draws nothing; if it is ever not the one asked, `NavDisplay` previews the pop and its `onBack` still asks.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = interception.intercepts(interception.topContentKey()) || !previewsPop(),
        onBackCompleted = onBack,
    )
}

/**
 * Screen side of the back: while [enabled], a back that would pop this screen's entry calls [onBack] instead of
 * popping it, and the screen decides what happens, usually asking first and then leaving through its own navigation.
 * [enabled] says in advance whether the screen would do anything but leave, so the host can keep a back gesture from
 * previewing a pop and a sheet can refuse to hide; the screen stays the authority on what [onBack] does. Outside an
 * entry of an [AppBackInterceptionHost] (a preview, a test without the host) it does nothing.
 */
@Composable
public fun AppBackInterceptor(enabled: Boolean, onBack: () -> Unit) {
    val scope = LocalAppBackInterception.current
    val interceptor = remember { Interceptor(enabled, onBack) }
    SideEffect {
        interceptor.enabled = enabled
        interceptor.onBack = onBack
    }
    DisposableEffect(scope, interceptor) {
        val contentKey = scope?.contentKey
        if (contentKey != null) scope.interception.register(contentKey, interceptor)
        onDispose { if (contentKey != null) scope.interception.unregister(contentKey, interceptor) }
    }
}

/** One screen's registration: whether it asks now, read in composition by the host, and what it does then. */
@Stable
internal class Interceptor(enabled: Boolean, var onBack: () -> Unit) {
    var enabled: Boolean by mutableStateOf(enabled)
}

/**
 * The host's registry: at most one [Interceptor] per entry, named by the entry's content key, in snapshot state so
 * that whether the top entry intercepts can be read in composition. A back is resolved by key, never by who is
 * composed or who registered last.
 */
@Stable
internal class AppBackInterception(val topContentKey: () -> Any, private val pop: () -> Unit) {
    private val interceptors = mutableStateMapOf<Any, Interceptor>()

    /** Whether the entry [contentKey] has an enabled interceptor, so a back for it asks instead of popping. */
    fun intercepts(contentKey: Any): Boolean = interceptors[contentKey]?.enabled == true

    /**
     * The one function every back ends in. A back for an entry that is not on top now does nothing; an entry that
     * intercepts is asked and nothing is popped; any other entry is popped.
     */
    fun back(contentKey: Any) {
        if (contentKey != topContentKey()) return
        val interceptor = interceptors[contentKey]
        if (interceptor != null && interceptor.enabled) interceptor.onBack() else pop()
    }

    fun register(contentKey: Any, interceptor: Interceptor) {
        interceptors[contentKey] = interceptor
    }

    /** Removes [interceptor] only while it is the one for [contentKey]: a newer one may have taken its place. */
    fun unregister(contentKey: Any, interceptor: Interceptor) {
        if (interceptors[contentKey] === interceptor) interceptors.remove(contentKey)
    }

    /** Called with the content key of an entry that left the stack and the composition. */
    fun forget(contentKey: Any) {
        interceptors.remove(contentKey)
    }
}

/**
 * What [LocalAppBackInterception] carries: the host's registry and the content key of the entry it is read in, or
 * `null` outside any entry (the form scenes, which name their own form).
 */
@Immutable
internal class AppBackScope(val interception: AppBackInterception, val contentKey: Any?)

/** The host's registry and the entry it is read in; null where there is no host, so an interceptor does nothing. */
internal val LocalAppBackInterception: ProvidableCompositionLocal<AppBackScope?> = staticCompositionLocalOf { null }
