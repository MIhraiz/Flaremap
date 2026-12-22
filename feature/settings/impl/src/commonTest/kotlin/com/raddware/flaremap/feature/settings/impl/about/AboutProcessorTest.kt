package com.raddware.flaremap.feature.settings.impl.about

import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.feature.settings.impl.FakeSettingsNavigation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** About's Processor, Reducer and policy on a real Store (StoreHarness), with a fake build and navigation. */
class AboutProcessorTest {
    private val navigation = FakeSettingsNavigation()

    private fun buildOf(version: String) = object : BuildInfo {
        override val isDebug: Boolean = false
        override val appVersion: String = version
        override val platform: String = "Test"
        override val buildNumber: String = "1"
        override val systemVersion: String = "Test 1"
    }

    private fun TestScope.harness(buildInfo: BuildInfo = buildOf("1.2.3")) = StoreHarness(
        this,
        AboutState(),
        StoreLogic(AboutProcessor(buildInfo, navigation), AboutReducer, ::aboutPolicy),
        startIntents = listOf<AboutIntent>(AboutIntent.Load),
    )

    @Test
    fun theVersionIsLoadingUntilItIsRead() = runTest {
        val harness = harness()

        assertEquals(AboutState(), harness.state)
    }

    @Test
    fun theVersionIsTheBuildsVersion() = runTest {
        val harness = harness()
        advanceUntilIdle()

        assertEquals(AboutState(ScreenPhase.Content(), "1.2.3"), harness.state)
    }

    @Test
    fun aBuildWithNoVersionIsContentWithNoVersion() = runTest {
        val harness = harness(buildOf(""))
        advanceUntilIdle()

        assertEquals(AboutState(ScreenPhase.Content(), ""), harness.state)
    }

    /** A build that cannot be read shows no version, and the Store goes on (MVI-07, MVI-08). */
    @Test
    fun aBuildThatThrowsIsNoVersionAndTheStoreGoesOn() = runTest {
        val throwing = object : BuildInfo {
            override val isDebug: Boolean = false
            override val appVersion: String get() = error("build")
            override val platform: String = "Test"
            override val buildNumber: String = "1"
            override val systemVersion: String = "Test 1"
        }
        val harness = harness(throwing)
        advanceUntilIdle()

        assertEquals(AboutState(ScreenPhase.Content(), ""), harness.state)
        assertEquals(1, harness.failures.size)

        harness.dispatch(AboutIntent.Back)
        advanceUntilIdle()
        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.LeaveAbout), navigation.calls)
    }

    @Test
    fun theLicencesButtonOpensTheLicences() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(AboutIntent.OpenLicences)
        advanceUntilIdle()

        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.OpenLicences), navigation.calls)
    }

    @Test
    fun theLicencesBackLeavesTheLicencesNotAbout() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(AboutIntent.BackFromLicences)
        advanceUntilIdle()

        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.LeaveLicences), navigation.calls)
    }

    @Test
    fun backGoesBack() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(AboutIntent.Back)
        advanceUntilIdle()

        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.LeaveAbout), navigation.calls)
    }

    /** Taps in the same event navigate once. */
    @Test
    fun tapsInTheSameEventNavigateOnce() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(AboutIntent.OpenLicences)
        harness.dispatch(AboutIntent.Back)
        advanceUntilIdle()

        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.OpenLicences), navigation.calls)
    }
}
