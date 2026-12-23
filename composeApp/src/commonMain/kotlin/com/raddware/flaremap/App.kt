package com.raddware.flaremap

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppShellInsetProvider
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppToastLayer
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.toast.ToastCenter
import com.raddware.flaremap.core.toast.ToastHost
import org.koin.mp.KoinPlatform

/**
 * The root every platform shows, after its entry has started Koin. A composition root (DI-02). It follows the stored
 * logging setting while it is shown; until the first read, log lines wait in memory (ADR 0008). There is no
 * application scope before C30, so the root's composition runs it. It shows the app's logo until the data is open, the
 * stored language, theme and motion are read (owner, 2026-12-12) and the start is decided: the app, or onboarding while
 * nobody exists or it was not finished (ADR 0014). Data that cannot be opened is the start error, in the device's
 * language and the System theme, which stays until all of that is so (ADR 0015). After that everything below
 * it is in the stored theme (ADR 0007) and language (ADR 0012), and moves as the stored motion setting and the device
 * say. The back stack is saved with the root's saved state and restored into the navigator before the
 * host shows it (plan, D3). The debug crash overlay is composed first, so its controls come first in the tab order, and
 * drawn above the host (ADR 0010, decision 3); without the debug tools it draws nothing. On Android, Back at the first
 * screen asks for a second Back before the app is left (owner, 2026-12-05). The shell draws the navigation pill and the
 * quick-log button on a compact window, at the root of a destination (plan S3), and the window's toast host above them.
 * While a change waits because it would drop unsaved changes, "Discard changes?" is open above everything (S995).
 * The last run's crash record is offered once per run, over Today, never over onboarding or the start error (ADR 0008).
 */
@Composable
public fun App(modifier: Modifier = Modifier) {
    AppRoot(appEntries, modifier)
}

/**
 * The root of [App] over the given [entries]; a test gives its own to see what the screens receive from the shell. The
 * language is the stored setting's, followed from the app's start (ADR 0012); a test sets it through the store. [start]
 * decides between the app and onboarding; a test gives one whose reads fail, and a [systemBack] that leaves the app.
 */
@Composable
internal fun AppRoot(
    entries: EntryProviderScope<NavKey>.() -> Unit,
    modifier: Modifier = Modifier,
    start: StartFollower = remember { KoinPlatform.getKoin().get<StartFollower>() },
    systemBack: SystemBack = remember { KoinPlatform.getKoin().get<SystemBack>() },
) {
    val navigator = remember { KoinPlatform.getKoin().get<AppNavigator>() }
    val logger = remember { KoinPlatform.getKoin().get<AppLogger>() }
    val loggingSwitch = remember { KoinPlatform.getKoin().get<LoggingSwitch>() }
    val maskingSwitch = remember { KoinPlatform.getKoin().get<MaskingSwitch>() }
    val appearance = remember { KoinPlatform.getKoin().get<AppearanceSettings>() }
    val languageSetting = remember { KoinPlatform.getKoin().get<LanguageSetting>() }
    val shellMessages = remember { KoinPlatform.getKoin().get<ShellMessages>() }
    val undoOffers = remember { KoinPlatform.getKoin().get<UndoOfferOnPersonSwitch>() }
    val shell = remember { KoinPlatform.getKoin().get<ShellStore>() }
    val crashOffer = remember { KoinPlatform.getKoin().get<CrashOfferStore>() }
    val toastCenter = remember { KoinPlatform.getKoin().get<ToastCenter>() }
    val startup = remember { KoinPlatform.getKoin().get<StartupSettings>() }
    val startState by start.state.collectAsState()
    // Collected, so the logo's spoken name and direction follow a language read during the hold.
    val shownLanguage by languageSetting.language.collectAsState()
    LaunchedEffect(loggingSwitch) { loggingSwitch.follow() }
    LaunchedEffect(maskingSwitch) { maskingSwitch.follow() }
    LaunchedEffect(undoOffers) { undoOffers.follow() }
    LaunchedEffect(start) { start.follow() }
    val isStartErrorShown = startState is StartState.Failed
    // Each composition sends it again; the Reducer keeps one reason, so a repeat changes nothing.
    SideEffect { shell.dispatch(ShellIntent.StartErrorShown(isStartErrorShown)) }
    SideEffect { startup.onRootShown() }
    SavedBackStack(navigator, logger)
    // The start error draws no toasts, so it does not ask for a second Back either (S1005).
    ExitOnSecondBack(navigator, systemBack.leavesAppAtRoot && !isStartErrorShown, shellMessages)
    StartupGate(startState != StartState.Reading, shownLanguage, startup::onContentComposed, modifier) {
        if (isStartErrorShown) {
            StartErrorProvider(languageSetting, appearance) {
                // Asked for only here, so its first State has the cause.
                val startError = remember { KoinPlatform.getKoin().get<StartErrorStore>() }
                val state by startError.state.collectAsState()
                AppWindowSizeProvider(currentAppWindowSize()) { StartErrorScreen(state, startError::dispatch) }
            }
        } else {
            // Composed anew after the start error too, so it begins with the settings just read.
            LocalAppProvider(languageSetting, appearance) {
                AppWindowSizeProvider(currentAppWindowSize()) {
                    AppWindow(navigator, shell, crashOffer, toastCenter, entries)
                }
            }
        }
    }
}

/** The app's host with what the shell and the toasts draw over it, in the window size [AppRoot] provides. */
@Composable
private fun AppWindow(
    navigator: AppNavigator,
    shell: ShellStore,
    crashOffer: CrashOfferStore,
    toastCenter: ToastCenter,
    entries: EntryProviderScope<NavKey>.() -> Unit,
) {
    val windowSize = AppTheme.windowSize
    val shellState by shell.state.collectAsState()
    val navigation = shellNavigation(shellState, windowSize, isKeyboardVisible())
    val insets = shellInsetsOf(navigation?.kind)
    // The sheets and dialogs draw the window's toasts above their scrim (ADR 0011, layer amendment, S656).
    AppToastLayer {
        Box {
            CrashOverlay(Modifier.zIndex(1f))
            AppShellInsetProvider(bottom = insets.bottom, start = insets.start) {
                AppNavHost(
                    navigator = navigator,
                    goBackFrom = navigator::goBackFrom,
                    backWouldAsk = { navigator.backWouldAsk },
                    entries = entries,
                )
            }
            if (navigation != null) {
                ShellNavigation(
                    navigation = navigation,
                    onSelect = { shell.dispatch(ShellIntent.SelectDestination(it)) },
                    onQuickLog = { shell.dispatch(ShellIntent.OpenQuickLog) },
                )
            }
            DiscardQuestion(isAsked = shellState.asksToDiscard, onAnswer = shell::dispatch)
            val pillClearance = insets.bottom.takeIf { navigation?.kind == ShellNavigationKind.Pill }
            ToastHost(toastCenter, clearance = pillClearance, startInset = insets.start)
            val offer by crashOffer.state.collectAsState()
            if (offer.isShownOver(shellState)) CrashOfferDialog(offer, crashOffer::dispatch)
        }
    }
}
