package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.ArabicDataStrings
import com.raddware.flaremap.core.data.EnglishDataStrings
import com.raddware.flaremap.core.data.UnitKey
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BuiltInTemplatesTest {
    private val repository = JsonTemplateRepository(BuiltInTemplates.JSON)

    @Test
    fun theShippedFileHasTheFiveTemplatesInOrderAllDrafts() = runTest {
        val templates = repository.templates(AppLanguage.English).value()
        assertEquals(listOf("eczema", "ibs", "migraine", "asthma", "acne"), templates.map { it.key })
        assertEquals(TemplateKey.entries.map(EnglishDataStrings.templates::template), templates.map { it.name })
        assertTrue(templates.all { it.draft })
    }

    @Test
    fun theTemplatesAreNamedInTheLanguageAskedForWithTheSameKeysAndTypes() = runTest {
        val english = repository.templates(AppLanguage.English).value()
        val arabic = repository.templates(AppLanguage.Arabic).value()

        assertEquals(english.map { it.key }, arabic.map { it.key })
        assertEquals(english.map { t -> t.metrics.map { it.type } }, arabic.map { t -> t.metrics.map { it.type } })
        val ibs = arabic.single { it.key == "ibs" }
        assertEquals(ArabicDataStrings.templates.template(TemplateKey.Ibs), ibs.name)
        assertEquals(ArabicDataStrings.templates.metric(MetricKey.AbdominalPain), ibs.metrics.first().name)
        assertEquals(ArabicDataStrings.units.name(UnitKey.Movements), ibs.metrics.single { it.unit != null }.unit)
        english.zip(arabic).forEach { (inEnglish, inArabic) ->
            assertTrue(inEnglish.name != inArabic.name, inEnglish.key)
            inEnglish.metrics.zip(inArabic.metrics).forEach { assertTrue(it.first.name != it.second.name) }
        }
    }

    @Test
    fun everyShippedTemplateHasFourToSevenMetricsThatAreValidAsStoredInEachLanguage() = runTest {
        AppLanguage.entries.forEach { language ->
            repository.templates(language).value().forEach { template ->
                assertTrue(template.metrics.size in 4..7, "${template.key} has ${template.metrics.size} metrics")
                assertEquals(template.name, IllnessRules.validName(template.name), template.key)
                template.metrics.forEach {
                    assertEquals(it, IllnessRules.validMetric(it), "$language ${template.key}: ${it.name}")
                }
                val names = template.metrics.map { it.name }
                assertEquals(null, IllnessRules.repeatedName(names), "$language ${template.key} repeats a metric name")
            }
        }
    }

    @Test
    fun theTemplatesUseTheTypesTheirIllnessesNeed() = runTest {
        val byKey = repository.templates(AppLanguage.English).value().associateBy { it.key }
        fun types(key: String) = byKey.getValue(key).metrics.map { it.type }.toSet()

        assertTrue(MetricType.Bristol in types("ibs"))
        assertTrue(MetricType.BodyArea in types("eczema"))
        assertTrue(MetricType.Photo in types("eczema"))
        assertTrue(MetricType.Duration in types("migraine"))
        assertEquals("puffs", byKey.getValue("asthma").metrics.single { it.type == MetricType.Count }.unit)
    }

    @Test
    fun aShippedFileThatDoesNotParseIsUnexpected() = runTest {
        assertEquals(Outcome.Failure(AppError.Unexpected), JsonTemplateRepository("{").templates(AppLanguage.English))
    }

    @Test
    fun anIllnessMadeFromATemplateGetsItsMetricsAndItsKeyInTheLanguageOfThatMoment() = withDatabase { database ->
        val f = fixture(database)
        val template = repository.templates(AppLanguage.Arabic).value().first { it.key == "ibs" }
        val details = ECZEMA.copy(name = template.name)

        val illness = f.illnesses.create(f.sam.id, details, template.metrics, template.key).saved()

        assertEquals("ibs", illness.templateKey)
        assertEquals(ArabicDataStrings.templates.template(TemplateKey.Ibs), illness.name)
        val metrics = f.metrics.observeActive(illness.id).first().value()
        val stored = metrics.map { MetricDetails(it.type, it.name, it.required, it.direction, it.unit) }
        assertEquals(template.metrics, stored)
        assertEquals(template.metrics.indices.toList(), metrics.map { it.position })
    }

    @Test
    fun blankIsAnIllnessWithNoTemplateAndNoMetrics() = withDatabase { database ->
        val f = fixture(database)

        val illness = f.illnesses.create(f.sam.id, ECZEMA).saved()

        assertEquals(null, illness.templateKey)
        assertEquals(Outcome.Success(emptyList()), f.metrics.observeActive(illness.id).first())
    }
}
