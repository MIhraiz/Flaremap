package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.mvi.Store
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.annotation.Single

/** The banner's Store: a plain Store, not a ViewModel, because there is no navigation entry at the root (ADR 0010). */
internal typealias CrashBannerStore = Store<CrashBannerState, CrashBannerIntent, CrashBannerPartial, Nothing>

/**
 * The banner's one Store for the life of the process, on a main-dispatcher scope created here (KT-05), so it also
 * survives an Android activity being recreated (ADR 0010, decision 3). It starts by observing the feed (MVI-13).
 */
@Single
internal fun crashBannerStore(feed: CrashFeed, logger: AppLogger, dispatchers: AppDispatchers): CrashBannerStore =
    Store(
        initialState = CrashBannerState(),
        logic = StoreLogic(CrashBannerProcessor(feed), CrashBannerReducer, ::crashBannerPolicy),
        config = crashBannerConfig(logger),
        scope = CoroutineScope(SupervisorJob() + dispatchers.main),
        startIntents = listOf(CrashBannerIntent.ObserveRecords),
    )

/** Never fails fast, and logs each failure without telling the sink, so the banner cannot feed itself (ADR 0010). */
internal fun crashBannerConfig(logger: AppLogger): StoreConfig =
    StoreConfig(failFast = false, onFailure = storeFailureLogger(logger))
