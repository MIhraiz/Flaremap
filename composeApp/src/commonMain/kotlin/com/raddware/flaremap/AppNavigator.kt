package com.raddware.flaremap

import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single
import kotlin.coroutines.EmptyCoroutineContext

/** Where the app starts, and where Back at another destination's root returns to (ADR 0004). */
internal val StartRoute: NavKey = TodayRoute

/**
 * The back stacks of the top-level destinations, one per open destination, each named by its root route (ADR 0004,
 * amendment of 2026-12-05). The host gets every kept stack in one list, the shown one last, so the entries of a
 * destination the user left keep their saved state and ViewModels. Owner, 2026-12-05 ("Back goes to Today"): Back at
 * the root of another destination returns to the start destination, and going to the start destination, by Back or by
 * switching, drops every other stack; switching between other destinations keeps both. So the start stack is the only
 * stack or the one directly below the shown one, and a predictive back gesture shows it. Onboarding is the exception:
 * it is shown as the only stack, with no start stack under it (ADR 0014, decision 4; amendment of 2026-12-20).
 *
 * Every change is handed to the main dispatcher, whichever dispatcher the caller is on, and changes apply in call
 * order (NAV-04). No coroutine scope is needed: each change is a plain block given to the dispatcher (KT-05). The
 * list and the shown destination are mirrored into flows in the same block, because snapshot state is not seen as a
 * `Flow` without a composition (ADR 0010, "Not verified").
 *
 * A change by the user that would drop an editor with unsaved changes waits in [heldChange] until [answerHeldChange]
 * (amendment of 2026-12-20). A screen's own leave, which has asked already, [startOver] and [restore] never wait.
 */
@Single
internal class AppNavigator(private val dispatchers: AppDispatchers) : Navigator {
    /**
     * The next check-in's number: past every check-in that was ever in the stacks, restored ones included, so a new one
     * is never equal to one still leaving, and past [restoredOpening] (ADR 0004, addendum of 2026-12-23).
     */
    private var nextCheckIn = 0

    /**
     * Past the number of every route told apart by one ([openingNumber]) that was ever in the stacks, restored ones
     * included: what is saved with the stacks (ADR 0004, addendum of 2026-12-23).
     */
    private var nextOpening = 0

    /** The number saved with the restored stacks, 0 without a restore: no [EditorOpenings] gives a lower one. */
    var restoredOpening = 0
        private set

    /** The kept stacks, the shown one last; changed only on the main dispatcher or by [restore], and shown at once. */
    private var stacks: BackStacks = listOf(listOf(StartRoute))
        set(value) {
            waitingLeaves.keepOnly(value)
            // A change that waits, or alters nothing, shows nothing new.
            if (value == field) return
            field = value
            val list = value.flatten()
            nextCheckIn = list.filterIsInstance<CheckInRoute>().maxOfOrNull { it.opening + 1 }
                ?.coerceAtLeast(nextCheckIn) ?: nextCheckIn
            nextOpening = maxOf(nextOpening, list.maxOf { (it.openingNumber ?: -1) + 1 })
            shown.clear()
            shown.addAll(list)
            mirror.value = list
            destination.value = value.last().first()
            shownStack.value = value.last()
        }
    private val shown = mutableStateListOf(StartRoute)
    private val mirror = MutableStateFlow(shown.toList())
    private val destination = MutableStateFlow(StartRoute)
    private val shownStack = MutableStateFlow(listOf<NavKey>(StartRoute))

    /** The host's list as a `Flow`. Only tests read it; app code reads [shownStackFlow]. */
    val backStackFlow: StateFlow<List<NavKey>> = mirror.asStateFlow()

    /** The root route of the shown destination, for the shell (ADR 0004). */
    val activeDestination: StateFlow<NavKey> = destination.asStateFlow()

    /**
     * The shown stack alone (its first route is the shown destination's root), published in the same block as the
     * rest, so the shell reads the destination and whether it is at its root from one observation.
     */
    val shownStackFlow: StateFlow<List<NavKey>> = shownStack.asStateFlow()

    /** The editors that are open, and the change that waits for the user's answer about them. */
    val heldChange = HeldChange()

    /** The screens that asked to leave while covered, which leave once they are on top. */
    val waitingLeaves = WaitingLeaves()

    /**
     * Whether a back now would have to wait for an answer, so the host previews no pop. Backed by the snapshot state of
     * the stacks; what an editor has to lose is read with it, and does not change while another destination is shown.
     */
    val backWouldAsk: Boolean get() = shown.isNotEmpty() && heldChange.wouldAsk(stacks, stacks.popped())

    override val backStack: List<NavKey> get() = shown

    override val canGoBack: Boolean get() = shown.size > 1

    override fun navigate(route: NavKey) {
        change { it.withShown { stack -> stack + route } }
    }

    /**
     * Pushes [route] onto the shown stack, or puts it in place of the top route when [replaces] accepts that one, in
     * one change on the main dispatcher, so nothing ever sees the stack between the two (L5). The top is judged when
     * the change runs, after every change queued before it (NAV-04). With [replaceRun], every route at the top that
     * [replaces] accepts goes, not only the last, so Back returns to what was below the whole run. Nothing changes
     * when [unlessOnTop] accepts the top, so a second call queued with the first does not open a second screen (S681).
     */
    fun navigateReplacing(
        route: NavKey,
        replaceRun: Boolean = false,
        unlessOnTop: (NavKey) -> Boolean = { false },
        replaces: (NavKey) -> Boolean,
    ) {
        change {
            it.withShown { stack ->
                when {
                    unlessOnTop(stack.last()) -> stack

                    !replaces(stack.last()) -> stack + route

                    // A run of screens of one family at the top (a section and the licences above it) goes together.
                    replaceRun -> stack.dropLastWhile(replaces).ifEmpty { stack.dropLast(1) } + route

                    else -> stack.dropLast(1) + route
                }
            }
        }
    }

    /**
     * Opens a new check-in on the shown stack (owner, 2026-12-07: "Open a new one here", "Ignore if one is on top"):
     * nothing happens when the top of the shown stack already is one. It gets a number no check-in had before, so it
     * never shares saved state, a ViewModel or a registered draft with another one, kept or still sliding out. Both are
     * decided when the change runs, after every change queued before it (NAV-04).
     */
    fun openCheckIn() {
        change { stacks ->
            stacks.withShown { stack ->
                if (stack.last() is CheckInRoute) stack else stack + CheckInRoute(opening = nextCheckIn)
            }
        }
    }

    /**
     * Shows the destination whose root is [root]: its kept stack, or a new stack of [root] alone. Going to the start
     * destination drops every other stack; going to another keeps the one it leaves. Nothing changes when [root] is
     * the shown destination's.
     */
    fun switchTo(root: NavKey) {
        change { stacks ->
            when (root) {
                stacks.last().first() -> stacks

                StartRoute -> listOf(stacks.startStack())

                else -> {
                    val others = stacks.filter { it.first() != root && it.first() != StartRoute }
                    others + listOf(stacks.startStack(), stacks.firstOrNull { it.first() == root } ?: listOf(root))
                }
            }
        }
    }

    /**
     * The app's own reset: puts a stack of [root], with [above] over it, alone in place of every stack, if [from]
     * accepts the shown destination's root. That is judged when it runs on the main dispatcher, after every change
     * queued before it (NAV-04), so a second call finds the first one done and changes nothing; [above] is opened only
     * by the reset that ran. It does not go through [change], the path of the user's navigation, so nothing that makes
     * the user's navigation wait makes this wait; a change that waits is dropped with the stacks it was made for, and
     * stays when [from] refuses (S1000).
     */
    fun startOver(root: NavKey, above: List<NavKey> = emptyList(), from: (NavKey) -> Boolean) {
        dispatchers.main.dispatch(
            EmptyCoroutineContext,
            Runnable {
                if (from(stacks.last().first())) stacks = heldChange.unasked(stacks, listOf(listOf(root) + above))
            },
        )
    }

    /**
     * Pops the shown stack. At the root of another destination it returns to the start destination and drops every
     * other stack (owner, 2026-12-05). At the start destination's root it does nothing.
     */
    override fun goBack() {
        change { it.popped() }
    }

    /**
     * Pops as [goBack] does, as many times as [pops] gives for the host's list when this change runs (ADR 0004,
     * amendment of 2026-12-14; NAV-06), all in that one change: judged after every change queued before it (NAV-04),
     * never when called, so two backs for one entry give one pop. Only the three [goBackFrom] in this file call it
     * (NAV-06): Kotlin has no file-private member, and detekt's limit of 11 functions leaves no room for them as
     * members (S640). With [isOwnLeave] a screen leaves by its own wish, which never waits for an answer.
     */
    internal fun goBackIf(isOwnLeave: Boolean = false, pops: (List<NavKey>) -> Int) {
        change(asks = !isOwnLeave) { stacks ->
            (0 until pops(stacks.flatten())).fold(stacks) { left, _ -> left.popped() }
        }
    }

    /** Ends the wait of the held change: applies it if the user agreed to [discard], otherwise drops it. */
    fun answerHeldChange(discard: Boolean) {
        change(asks = false) { heldChange.answered(it, discard) }
    }

    /** The stacks without the screens that wait to leave ([WaitingLeaves.left]): after a process end they are gone. */
    override fun snapshot(): NavigationSnapshot = NavigationSnapshot(waitingLeaves.left(stacks), nextOpening)

    /**
     * Applied at once, not queued: the root calls it on the main dispatcher before the host first reads the stack, so
     * the host never shows the start route first and the restored entries get their saved state back (ADR 0004).
     * The saved stacks are put in this navigator's order whatever order they were saved in: with the start destination
     * shown, it is the only stack, and otherwise it is directly below the shown stack, added if it is missing, so Back
     * leads there and Back at its root reaches the platform.
     * Onboarding shown comes back as its root alone, with nothing above or under it, and an onboarding stack that is
     * not the shown one is dropped (ADR 0014; S1001). This navigator's own snapshot, as after a rotation, keeps the
     * screens that wait to leave where they are.
     */
    override fun restore(snapshot: NavigationSnapshot) {
        nextCheckIn = maxOf(nextCheckIn, snapshot.nextOpening)
        nextOpening = maxOf(nextOpening, snapshot.nextOpening)
        restoredOpening = maxOf(restoredOpening, snapshot.nextOpening)
        val saved = snapshot.stacks
        val shownStack = saved.last()
        val start = saved.firstOrNull { it.first() == StartRoute } ?: listOf(StartRoute)
        val restored = when (shownStack.first()) {
            OnboardingRoute -> listOf(listOf(OnboardingRoute))

            StartRoute -> listOf(shownStack)

            else -> saved.dropLast(1).filter { it.first() !in listOf(StartRoute, OnboardingRoute) } +
                listOf(start, shownStack)
        }
        // This navigator's own snapshot, as after a rotation: the screens waiting to leave stay until they are on top.
        val kept = if (restored == waitingLeaves.left(stacks)) stacks else restored
        stacks = heldChange.unasked(stacks, kept)
    }

    /**
     * Runs [edit] of the stacks on the main dispatcher and shows its result (NAV-04). Every change but [startOver] and
     * [restore] goes through it, and none applies while onboarding is the shown root when it runs: it would put the
     * app's screens over onboarding with nobody in the app (ADR 0004, amendment of 2026-12-20; S1003). With [asks], the
     * user's navigation, the result waits while it would drop an editor with something to lose. A screen that asked to
     * leave while covered leaves in the change that puts it on top ([waitingLeaves]).
     */
    private fun change(asks: Boolean = true, edit: (BackStacks) -> BackStacks) {
        dispatchers.main.dispatch(
            EmptyCoroutineContext,
            Runnable {
                if (stacks.last().first() != OnboardingRoute) {
                    val next = waitingLeaves.applied(edit(stacks))
                    stacks = if (asks) heldChange.judged(stacks, next) else heldChange.unasked(stacks, next)
                }
            },
        )
    }
}

/**
 * Pushes [route] onto the shown stack unless [onTop] accepts its top route when the change runs, after every change
 * queued before it (NAV-04): a second tap that opens the same screen does nothing (owner, 2026-12-14).
 */
internal fun AppNavigator.navigateUnlessOnTop(route: NavKey, onTop: (NavKey) -> Boolean) {
    navigateReplacing(route, unlessOnTop = onTop) { false }
}

/**
 * Pops the shown stack as [AppNavigator.goBack] does, but only if, when the change runs, the host's list has [size]
 * entries and ends in [route] (NAV-06): the host names the top it read, so two backs for one entry give one pop, even
 * with two equal routes one above the other.
 */
internal fun AppNavigator.goBackFrom(route: NavKey, size: Int) {
    goBackIf { if (it.size == size && it.last() == route) 1 else 0 }
}

/**
 * Pops the shown stack only if [leaving] accepts its top when the change runs (NAV-06): a screen that leaves names its
 * own route type, so a second leave queued before the first ran pops nothing more.
 */
internal fun AppNavigator.goBackFrom(leaving: (NavKey) -> Boolean) {
    goBackIf(isOwnLeave = true) { if (leaving(it.last())) 1 else 0 }
}

/**
 * Pops the shown stack's top only if [leaving] accepts it when the change runs, as the other [goBackFrom] does, and in
 * the same change the screen directly under it too when [alsoLeaving] accepts that one (NAV-06; S806): a screen that
 * leaves together with the one that opened it, such as a saved new illness's editor with the templates under it,
 * names both, so a second leave queued before the first ran pops nothing more, and a screen not under it stays.
 *
 * With [waitsIfCovered], the last screen [leaving] accepts, if it is in a stack but not on top, leaves as soon as it is
 * on top ([AppNavigator.waitingLeaves]): an editor saved beside the check-in pane never stays behind with nothing left
 * to do (ADR 0004, amendment of 2026-12-20).
 */
internal fun AppNavigator.goBackFrom(
    leaving: (NavKey) -> Boolean,
    alsoLeaving: (NavKey) -> Boolean,
    waitsIfCovered: Boolean = false,
) {
    goBackIf(isOwnLeave = true) { list ->
        when {
            !leaving(list.last()) -> {
                if (waitsIfCovered) list.lastOrNull(leaving)?.let { waitingLeaves.add(it, alsoLeaving) }
                0
            }

            list.size > 2 && alsoLeaving(list[list.lastIndex - 1]) -> 2

            else -> 1
        }
    }
}

/** The start destination's stack, or a new one. */
private fun BackStacks.startStack(): List<NavKey> = firstOrNull { it.first() == StartRoute } ?: listOf(StartRoute)

/** These stacks with the shown one, the last, replaced by [edit] of it. */
private fun BackStacks.withShown(edit: (List<NavKey>) -> List<NavKey>): BackStacks = dropLast(1) + listOf(edit(last()))

/**
 * These stacks after a back: the shown stack popped; at another destination's root, the start destination alone
 * (owner, 2026-12-05); at the start destination's root, unchanged.
 */
private fun BackStacks.popped(): BackStacks {
    val current = last()
    return when {
        current.size > 1 -> dropLast(1) + listOf(current.dropLast(1))
        current.first() != StartRoute -> listOf(startStack())
        else -> this
    }
}
