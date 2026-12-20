package com.raddware.flaremap

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.raddware.flaremap.core.designsystem.AppModalRole
import com.raddware.flaremap.core.designsystem.AppPaneRole
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val DESTINATION_KEY = "destination"
private const val START_ERROR_KEY = "startError"
private const val SELECT_KEY = "select"
private const val QUICK_LOG_KEY = "quickLog"
private const val HELD_KEY = "held"
private const val ANSWER_KEY = "answer"

/**
 * Follows the navigator's shown destination, switches destination when one is picked and opens the quick log (ADR 0004,
 * amendment of 2026-12-05). The shell is part of `:composeApp`, so it navigates through [AppNavigator] itself; it never
 * writes State (MVI-07). A pick or a quick log while the shell is hidden (flare mode, onboarding, the lock) is ignored,
 * so a shortcut cannot get past the lock. The quick log opens a new check-in on the shown stack, also when an
 * unfinished one is kept in another stack, and does nothing when one is on top of the shown stack (owner, 2026-12-07);
 * [AppNavigator.openCheckIn] decides. It also follows the navigator's held change and takes the user's answer to it
 * (ADR 0004, amendment of 2026-12-20). The start error hides the shell too, so a desktop shortcut does not change the
 * stacks behind it (S1006).
 */
internal class ShellProcessor(
    private val navigator: AppNavigator,
    private val roleOf: (NavKey) -> EntryRole = ::appEntryRole,
) : Processor<ShellIntent, ShellState, ShellPartial, Nothing> {
    override fun process(intent: ShellIntent, state: () -> ShellState): Flow<Output<ShellPartial, Nothing>> = flow {
        when (intent) {
            ShellIntent.ObserveDestination -> navigator.shownStackFlow.collect { stack ->
                // Before the destination, so no State has onboarding shown and the shell not hidden.
                emit(Output.Partial(onboardingShown(stack.first())))
                val destination = destinationOf(stack.first())
                emit(Output.Partial(ShellPartial.DestinationChanged(destination, aboveRoot(stack, roleOf))))
            }

            ShellIntent.ObserveHeldChange -> navigator.heldChange.isHeld.collect { isHeld ->
                emit(Output.Partial(ShellPartial.HeldChanged(isHeld)))
            }

            is ShellIntent.StartErrorShown ->
                emit(Output.Partial(ShellPartial.HiddenChanged(ShellHideReason.StartError, intent.isShown)))

            is ShellIntent.SelectDestination -> if (state().isShown) navigator.switchTo(rootOf(intent.destination))

            ShellIntent.OpenQuickLog -> if (state().isShown) navigator.openCheckIn()

            ShellIntent.DiscardChanges -> navigator.answerHeldChange(discard = true)

            ShellIntent.KeepEditing -> navigator.answerHeldChange(discard = false)
        }
    }
}

/** Onboarding hides the shell while it is the shown root (ADR 0014, decision 4). */
private fun onboardingShown(root: NavKey): ShellPartial =
    ShellPartial.HiddenChanged(ShellHideReason.Onboarding, isHidden = root == OnboardingRoute)

/**
 * What [stack] holds above its root: nothing, only forms, details with or without forms over them, or anything else.
 * The roles are the entries' own metadata, read through [roleOf], in the same observation as the destination (S121).
 */
internal fun aboveRoot(stack: List<NavKey>, roleOf: (NavKey) -> EntryRole): ShellAbove {
    val roles = stack.drop(1).map(roleOf)
    return when {
        roles.isEmpty() -> ShellAbove.None
        roles.all { it == EntryRole.Form } -> ShellAbove.Forms
        roles.dropWhile { it == EntryRole.Detail }.all { it == EntryRole.Form } -> ShellAbove.Details
        else -> ShellAbove.Screens
    }
}

/**
 * How an entry opens, from its metadata: over a screen as a form (a menu counts as one), beside a list as a detail, or
 * as a screen.
 */
internal enum class EntryRole { Form, Detail, Screen }

private val appEntryProvider = entryProvider<NavKey>(fallback = { key -> NavEntry(key) {} }, builder = appEntries)

/** The [EntryRole] of the app's entry for [key]; a route without an entry counts as a screen. */
internal fun appEntryRole(key: NavKey): EntryRole = entryRoleOf(appEntryProvider(key))

/**
 * The [EntryRole] the [entry]'s metadata declares. A menu counts as a form: above the root the rail stays and the pill
 * gives way to its sheet, as for a form (ADR 0004, amendment of 2026-12-17; S715).
 */
internal fun entryRoleOf(entry: NavEntry<*>): EntryRole {
    val metadata = entry.metadata
    return when {
        AppModalRole.isForm(metadata) || AppModalRole.isMenu(metadata) -> EntryRole.Form
        AppPaneRole.isDetail(metadata) -> EntryRole.Detail
        else -> EntryRole.Screen
    }
}

/** The root route of each destination. */
internal fun rootOf(destination: ShellDestination): NavKey = when (destination) {
    ShellDestination.Today -> TodayRoute
    ShellDestination.Illnesses -> IllnessesRoute
    ShellDestination.Insights -> InsightsRoute
}

/** The destination whose root is [root], or `null` for any other root. */
internal fun destinationOf(root: NavKey): ShellDestination? =
    ShellDestination.entries.firstOrNull { rootOf(it) == root }

/**
 * How each shell intent runs (MVI-12): the destination is observed once for the Store's life; navigation is `Once` (P1
 * plan, decision 8), so a repeated tap in the same event switches once. The held change is observed once too, and the
 * two answers share one key, so the first one counts. The start error is applied in the order it was shown and left.
 */
internal fun shellPolicy(intent: ShellIntent): IntentPolicy = when (intent) {
    ShellIntent.ObserveDestination -> IntentPolicy.Once(DESTINATION_KEY)
    is ShellIntent.StartErrorShown -> IntentPolicy.Ordered(START_ERROR_KEY)
    is ShellIntent.SelectDestination -> IntentPolicy.Once(SELECT_KEY)
    ShellIntent.OpenQuickLog -> IntentPolicy.Once(QUICK_LOG_KEY)
    ShellIntent.ObserveHeldChange -> IntentPolicy.Once(HELD_KEY)
    ShellIntent.DiscardChanges, ShellIntent.KeepEditing -> IntentPolicy.Once(ANSWER_KEY)
}
