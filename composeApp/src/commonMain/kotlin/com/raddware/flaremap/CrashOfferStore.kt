package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.logging.CrashReports
import com.raddware.flaremap.core.mvi.StateStore
import com.raddware.flaremap.core.mvi.Store
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.feature.settings.api.LogsRoute
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.annotation.Single

/**
 * The crash offer's one Store for the life of the process, on a main-dispatcher scope created here (KT-05), so the
 * offer is asked for once per run and survives an Android activity being recreated. A plain Store, as [ShellStore] is,
 * and a class of its own, so Koin keys it by this type (DI-03). "View report" opens Settings, then Logs and reports
 * with its preview, so Back returns through Settings to Today.
 */
// The written `binds = []` must stay: without it Koin also binds the shared StateStore (DI-03).
@Single(binds = [])
internal class CrashOfferStore(
    crashes: CrashReports,
    navigator: AppNavigator,
    messages: ShellMessages,
    buildInfo: BuildInfo,
    config: StoreConfig,
    dispatchers: AppDispatchers,
) : StateStore<CrashOfferState, CrashOfferIntent, Nothing> by Store(
    initialState = CrashOfferState(isDesktop = buildInfo.platform == DESKTOP_PLATFORM),
    logic = StoreLogic(
        CrashOfferProcessor(
            crashes,
            openReport = navigator::openCrashReport,
            messages,
        ),
        CrashOfferReducer,
        ::crashOfferPolicy,
    ),
    config = config,
    scope = CoroutineScope(SupervisorJob() + dispatchers.main),
    startIntents = listOf(CrashOfferIntent.Check),
)

/** Opens Settings, then Logs and reports with its report's preview, so Back returns through Settings. */
internal fun AppNavigator.openCrashReport() {
    navigate(SettingsRoute)
    navigate(LogsRoute(openReport = true))
}
