package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.data.checkin.BodyRegion
import com.raddware.flaremap.core.data.illnesses.IllnessRules
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricKey
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.illnesses.TemplateKey
import com.raddware.flaremap.core.data.inventory.ExportColumn
import com.raddware.flaremap.core.data.inventory.ExportWord
import com.raddware.flaremap.core.data.meals.Portion
import com.raddware.flaremap.core.data.meals.StarterTagKey
import com.raddware.flaremap.core.data.meals.TagRules
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.sleep.DayKind
import com.raddware.flaremap.core.data.sleep.SleepTag
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.data.treatments.DoseStatus
import com.raddware.flaremap.core.data.treatments.TreatmentKind
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The built-in names in each language (ADR 0012, L10N-06). Every key has a text by construction (a `when` with no
 * `else`); these tests hold what the files used to check when they carried the names, now in every language.
 */
class DataStringsTest {
    private val languages = AppLanguage.entries.map(::dataStrings)

    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishDataStrings, dataStrings(AppLanguage.English))
        assertSame(ArabicDataStrings, dataStrings(AppLanguage.Arabic))
    }

    @Test
    fun everyNameIsValidAsStoredAndTheLanguagesDiffer() {
        val names = { strings: DataStrings ->
            TemplateKey.entries.map(strings.templates::template) + MetricKey.entries.map(strings.templates::metric) +
                StarterTagKey.entries.map(strings.tags::tag) + TrackerKey.entries.map(strings.trackers::tracker) +
                UnitKey.entries.map(strings.units::name) + ExportColumn.entries.map(strings.export::column) +
                ExportWord.entries.map(strings.export::word) + BodyRegion.entries.map(strings.export::region) +
                kinds(strings.export.kinds)
        }
        languages.forEach { strings ->
            names(strings).forEach { assertEquals(it, IllnessRules.validName(it), "'$it' is padded or blank") }
        }
        names(EnglishDataStrings).zip(names(ArabicDataStrings)).forEach { (english, arabic) ->
            assertTrue(english != arabic, "$english has no Arabic text of its own")
        }
    }

    @Test
    fun theStarterTagNamesAreValidTagNamesAndUniqueInEachLanguageAndAcrossThem() {
        languages.forEach { strings ->
            val names = StarterTagKey.entries.map(strings.tags::tag)
            names.forEach { assertEquals(it, TagRules.validName(it), "'$it' is not a valid tag name") }
            assertEquals(names.size, names.map(TagRules::key).toSet().size, "a name repeats within a language")
        }
        StarterTagKey.entries.forEach { tag ->
            val keys = AppLanguage.entries.map { TagRules.key(TagRules.starterName(tag, it)) }
            keys.forEach { assertEquals(listOf(tag), TagRules.startersNamed(it), "$tag shares a name with another") }
        }
    }

    @Test
    fun theHeadsAndTheBodyRegionsAreUniqueInEachLanguage() {
        languages.forEach { strings ->
            val heads = ExportColumn.entries.map(strings.export::column)
            val regions = BodyRegion.entries.map(strings.export::region)
            assertEquals(heads.size, heads.toSet().size)
            assertEquals(regions.size, regions.toSet().size)
        }
    }

    @Test
    fun anExportCellIsOneWholeTextInEachLanguage() {
        val english = EnglishDataStrings.export
        assertEquals("Face 5", english.regionSeverity("Face", 5))
        assertEquals("Water: 2 glasses", english.trackerAmount("Water", UnitKey.Glasses, 2))
        assertEquals("Stress: 4", english.trackerAmount("Stress", unit = null, count = 4))

        val arabic = ArabicDataStrings.export
        assertEquals("الوجه 5", arabic.regionSeverity("الوجه", 5))
        assertEquals("الماء: كوبان", arabic.trackerAmount("الماء", UnitKey.Glasses, 2))
        assertEquals("التوتر: 4", arabic.trackerAmount("التوتر", unit = null, count = 4))

        languages.forEach { strings ->
            assertEquals("Oats", strings.export.list(listOf("Oats")))
            assertEquals("\u2068ألبان\u2069; \u2068Oats\u2069", strings.export.list(listOf("ألبان", "Oats")))
        }
    }

    private fun kinds(kinds: DataStrings.ExportKinds): List<String> =
        Relation.entries.map(kinds::relation) + MetricType.entries.map(kinds::metricType) +
            MetricDirection.entries.mapNotNull(kinds::direction) + Portion.entries.map(kinds::portion) +
            SleepTag.entries.map(kinds::sleepTag) + DayKind.entries.map(kinds::dayKind) +
            TreatmentKind.entries.map(kinds::treatmentKind) + DoseStatus.entries.map(kinds::doseStatus)

    @Test
    fun theMetricNamesAreUniqueInEachLanguage() {
        languages.forEach { strings ->
            val names = MetricKey.entries.map(strings.templates::metric)
            assertEquals(names.size, names.map(TagRules::key).toSet().size)
        }
    }

    @Test
    fun anAmountIsOneWholeTextInEachLanguage() {
        assertEquals("1 puff", EnglishDataStrings.units.amount(UnitKey.Puffs, 1))
        assertEquals("3 puffs", EnglishDataStrings.units.amount(UnitKey.Puffs, 3))
        assertEquals("0 glasses", EnglishDataStrings.units.amount(UnitKey.Glasses, 0))
        assertEquals("puffs", EnglishDataStrings.units.name(UnitKey.Puffs))

        val arabic = ArabicDataStrings.units
        assertEquals("بخة واحدة", arabic.amount(UnitKey.Puffs, 1))
        assertEquals("بختان", arabic.amount(UnitKey.Puffs, 2))
        assertEquals("3 بخات", arabic.amount(UnitKey.Puffs, 3))
        assertEquals("11 بخة", arabic.amount(UnitKey.Puffs, 11))
        assertEquals("100 بخة", arabic.amount(UnitKey.Puffs, 100))
        assertEquals("بخات", arabic.name(UnitKey.Puffs))
        UnitKey.entries.forEach { unit ->
            listOf(0, 1, 2, 3, 11, 100).forEach { count ->
                languages.forEach { strings ->
                    val amount = strings.units.amount(unit, count)
                    val numberInWords = strings === ArabicDataStrings && count in 1..2
                    assertTrue(numberInWords || "$count" in amount, amount)
                }
            }
        }
    }
}
