package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BuiltInTemplatesTest {
    private val repository = JsonTemplateRepository(BuiltInTemplates.JSON)

    @Test
    fun theShippedFileHasTheFiveTemplatesInOrderAllDrafts() = runTest {
        val templates = repository.templates().value()

        assertEquals(listOf("eczema", "ibs", "migraine", "asthma", "acne"), templates.map { it.key })
        assertEquals(listOf("Eczema", "IBS", "Migraine", "Asthma", "Acne"), templates.map { it.name })
        assertTrue(templates.all { it.draft })
    }

    @Test
    fun everyShippedTemplateHasFourToSevenMetricsThatAreValidAsStored() = runTest {
        repository.templates().value().forEach { template ->
            assertTrue(template.metrics.size in 4..7, "${template.key} has ${template.metrics.size} metrics")
            template.metrics.forEach { assertEquals(it, IllnessRules.validMetric(it), "${template.key}: ${it.name}") }
        }
    }

    @Test
    fun theTemplatesUseTheTypesTheirIllnessesNeed() = runTest {
        val byKey = repository.templates().value().associateBy { it.key }
        fun types(key: String) = byKey.getValue(key).metrics.map { it.type }.toSet()

        assertTrue(MetricType.Bristol in types("ibs"))
        assertTrue(MetricType.BodyArea in types("eczema"))
        assertTrue(MetricType.Photo in types("eczema"))
        assertTrue(MetricType.Duration in types("migraine"))
        assertEquals("puffs", byKey.getValue("asthma").metrics.single { it.type == MetricType.Count }.unit)
    }

    @Test
    fun aShippedFileThatDoesNotParseIsUnexpected() = runTest {
        assertEquals(Outcome.Failure(AppError.Unexpected), JsonTemplateRepository("{").templates())
    }

    @Test
    fun anIllnessMadeFromATemplateGetsItsMetricsAndItsKey() = withDatabase { database ->
        val f = fixture(database)
        val template = repository.templates().value().first { it.key == "ibs" }

        val illness = f.illnesses.create(f.sam.id, ECZEMA, template.metrics, template.key).value()

        assertEquals("ibs", illness.templateKey)
        val metrics = f.metrics.observeActive(illness.id).first().value()
        val stored = metrics.map { MetricDetails(it.type, it.name, it.required, it.direction, it.unit) }
        assertEquals(template.metrics, stored)
        assertEquals(template.metrics.indices.toList(), metrics.map { it.position })
    }

    @Test
    fun blankIsAnIllnessWithNoTemplateAndNoMetrics() = withDatabase { database ->
        val f = fixture(database)

        val illness = f.illnesses.create(f.sam.id, ECZEMA).value()

        assertEquals(null, illness.templateKey)
        assertEquals(Outcome.Success(emptyList()), f.metrics.observeActive(illness.id).first())
    }
}
