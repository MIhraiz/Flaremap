package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.testing.FakeDataOpening
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The language setting (ADR 0012, section 2): System follows the device, a choice overrides it, a change is live. */
class LanguageSettingTest {
    private val opening = FakeDataOpening()

    @Test
    fun eachStoredTextIsItsChoiceAndAnyOtherIsSystem() {
        val cases = mapOf(
            null to LanguageChoice.System,
            LANGUAGE_SYSTEM to LanguageChoice.System,
            LANGUAGE_ENGLISH to LanguageChoice.English,
            LANGUAGE_ARABIC to LanguageChoice.Arabic,
            "Arabic" to LanguageChoice.System,
            "fr" to LanguageChoice.System,
            "" to LanguageChoice.System,
        )

        cases.forEach { (text, choice) -> assertEquals(choice, languageChoiceOf(text), "Stored: $text") }
    }

    @Test
    fun systemFollowsTheDeviceAndAnUnknownDeviceLanguageIsEnglish() {
        val cases = mapOf(
            "en" to AppLanguage.English,
            "en-GB" to AppLanguage.English,
            "ar" to AppLanguage.Arabic,
            "ar-EG" to AppLanguage.Arabic,
            "ar_SA" to AppLanguage.Arabic,
            "AR" to AppLanguage.Arabic,
            "fr-FR" to AppLanguage.English,
            "de" to AppLanguage.English,
            "" to AppLanguage.English,
        )

        cases.forEach { (tag, language) -> assertEquals(language, LanguageChoice.System.resolve(tag), "Device: $tag") }
    }

    @Test
    fun aChoiceOverridesTheDevice() {
        assertEquals(AppLanguage.English, LanguageChoice.English.resolve("ar-EG"))
        assertEquals(AppLanguage.Arabic, LanguageChoice.Arabic.resolve("en-US"))
        assertEquals(AppLanguage.Arabic, LanguageChoice.Arabic.resolve("fr"))
    }

    @Test
    fun theFirstValueIsTheDevicesLanguageBeforeTheStoredChoiceArrives() {
        val store = MemorySettingsStore(LANGUAGE_ENGLISH)

        assertEquals(AppLanguage.Arabic, LanguageSetting(store, opening, FakeDeviceLanguage("ar-JO")).language.value)
        assertEquals(AppLanguage.English, LanguageSetting(store, opening, FakeDeviceLanguage("fr")).language.value)
    }

    @Test
    fun theStoredChoiceAndEachChangeApplyWhileFollowed() = runTest {
        val store = MemorySettingsStore(null)
        val setting = LanguageSetting(store, opening, FakeDeviceLanguage("en"))
        followIn(setting)

        assertEquals(AppLanguage.English, setting.language.value)
        // On an English device each System step, and the unknown text that means System, turns the language back.
        val changes = listOf(LANGUAGE_ARABIC, LANGUAGE_SYSTEM, LANGUAGE_ARABIC, "unknown", LANGUAGE_ENGLISH)
        val seen = changes.map { text ->
            store.put(SettingKey.Language, text)
            runCurrent()
            setting.language.value
        }

        val expected = listOf(
            AppLanguage.Arabic,
            AppLanguage.English,
            AppLanguage.Arabic,
            AppLanguage.English,
            AppLanguage.English,
        )
        assertEquals(expected, seen)
    }

    @Test
    fun followingAgainReadsTheDeviceAgain() = runTest {
        val device = FakeDeviceLanguage("en")
        val setting = LanguageSetting(MemorySettingsStore(LANGUAGE_SYSTEM), opening, device)
        val first = backgroundScope.launch { setting.follow() }
        runCurrent()
        assertEquals(AppLanguage.English, setting.language.value)

        first.cancel()
        device.current = "ar-EG"
        followIn(setting)

        assertEquals(AppLanguage.Arabic, setting.language.value)
    }

    @Test
    fun readingTheDeviceAgainChangesSystemAndKeepsAChoice() = runTest {
        val device = FakeDeviceLanguage("en")
        val store = MemorySettingsStore(LANGUAGE_SYSTEM)
        val setting = LanguageSetting(store, opening, device)
        followIn(setting)

        device.current = "ar"
        setting.readDevice()
        runCurrent()
        assertEquals(AppLanguage.Arabic, setting.language.value, "System follows the device read again")

        store.put(SettingKey.Language, LANGUAGE_ENGLISH)
        runCurrent()
        device.current = "ar-EG"
        setting.readDevice()
        runCurrent()
        assertEquals(AppLanguage.English, setting.language.value, "A choice stays whatever the device says")
    }

    /**
     * A device read and a stored change that arrive together, in either order, end in the language of both: one
     * writer applies them in the order they came (the threads themselves cannot be interleaved here).
     */
    @Test
    fun aDeviceReadAndAStoredChangeTogetherEndInTheLatestOfBoth() = runTest {
        val device = FakeDeviceLanguage("en")
        val store = MemorySettingsStore(LANGUAGE_SYSTEM)
        val setting = LanguageSetting(store, opening, device)
        followIn(setting)

        device.current = "ar"
        setting.readDevice()
        store.put(SettingKey.Language, LANGUAGE_ENGLISH)
        runCurrent()
        assertEquals(AppLanguage.English, setting.language.value, "The choice, whatever the device")

        store.put(SettingKey.Language, LANGUAGE_SYSTEM)
        device.current = "en-GB"
        setting.readDevice()
        device.current = "ar-JO"
        setting.readDevice()
        runCurrent()
        assertEquals(AppLanguage.Arabic, setting.language.value, "System, in the device's latest language")
    }

    @Test
    fun itIsReadAfterTheFirstReadOrAFailureAndNotBefore() = runTest {
        val never = object : SettingsStore {
            override fun observe(key: SettingKey): Flow<Outcome<String?>> = emptyFlow<Outcome<String?>>().onStart {
                awaitCancellation()
            }

            override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Success(Unit)
        }
        val waiting = LanguageSetting(never, opening, FakeDeviceLanguage("en"))
        followIn(waiting)
        assertFalse(waiting.isRead.value, "No answer yet")

        val stored = LanguageSetting(MemorySettingsStore(LANGUAGE_ARABIC), opening, FakeDeviceLanguage("en"))
        assertFalse(stored.isRead.value, "Not read before following")
        followIn(stored)
        assertTrue(stored.isRead.value, "Read")

        val failing = LanguageSetting(FailingSettingsStore, opening, FakeDeviceLanguage("ar"))
        failing.follow()
        assertTrue(failing.isRead.value, "A failed read counts as read")
        assertEquals(AppLanguage.Arabic, failing.language.value, "and leaves System, the device's language")
    }

    @Test
    fun aFailedReadKeepsTheLanguageShown() = runTest {
        val store = object : SettingsStore {
            override fun observe(key: SettingKey): Flow<Outcome<String?>> =
                flowOf(Outcome.Success(LANGUAGE_ARABIC), Outcome.Failure(AppError.Storage))

            override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Success(Unit)
        }
        val setting = LanguageSetting(store, opening, FakeDeviceLanguage("en"))

        setting.follow()

        assertEquals(AppLanguage.Arabic, setting.language.value)
    }

    @Test
    fun theChoiceIsStoredAndReadBackByANewSetting() = runTest {
        val koin = startTestApp()
        try {
            val store = koin.get<SettingsStore>()
            assertEquals(Outcome.Success(Unit), store.put(SettingKey.Language, LANGUAGE_ARABIC))
            val later = LanguageSetting(store, opening, FakeDeviceLanguage("en"))
            backgroundScope.launch { later.follow() }

            // The real store reads on its own thread; the test waits for the stored choice, or times out.
            assertEquals(AppLanguage.Arabic, later.language.first { it == AppLanguage.Arabic })
            assertSame(koin.get<LanguageSetting>(), koin.get<LanguageSource>())
        } finally {
            stopTestApp()
        }
    }

    private fun TestScope.followIn(setting: LanguageSetting) {
        backgroundScope.launch { setting.follow() }
        runCurrent()
    }
}

/** A store whose read fails at once, then ends, as the real store does. */
private object FailingSettingsStore : SettingsStore {
    override fun observe(key: SettingKey): Flow<Outcome<String?>> = flowOf(Outcome.Failure(AppError.Storage))

    override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Failure(AppError.Storage)
}

/** One stored value per key in memory, each observer seeing the current value and then each change. */
private class MemorySettingsStore(language: String?) : SettingsStore {
    private val values = MutableStateFlow(mapOf(SettingKey.Language to language))

    override fun observe(key: SettingKey): Flow<Outcome<String?>> = values.map { Outcome.Success(it[key]) }

    override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> {
        values.value += key to value
        return Outcome.Success(Unit)
    }
}
