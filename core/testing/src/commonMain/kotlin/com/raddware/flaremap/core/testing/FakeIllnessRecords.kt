package com.raddware.flaremap.core.testing

/** The fakes whose records can name an illness, for [FakeOnboardingIllnesses]. One left out has no records. */
public class FakeIllnessRecords(
    internal val checkIns: FakeCheckInRepository? = null,
    internal val flares: FakeFlareRepository? = null,
    internal val treatments: FakeTreatmentRepository? = null,
    internal val sleep: FakeSleepData? = null,
    internal val flareSettings: FakeFlareSettingsRepository? = null,
)
