package com.raddware.flaremap.feature.illnesses.impl.editor

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.EditedMetric
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricRepository
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.illnesses.TemplateRepository
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.localization.LanguageSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Single

/** A stored illness with its active metrics in their order. */
internal data class StoredIllness(val illness: Illness, val metrics: List<Metric>)

/** Where the illness editor reads and writes; every failure is an `Outcome.Failure`, never a throw. */
internal interface IllnessEditorSource {
    /** The illness [illnessId] with its active metrics, then each change; `null` once it is gone. */
    fun illness(illnessId: String): Flow<Outcome<StoredIllness?>>

    /** The template [key] named in the app language of this moment (S808), or `null` when it is not offered. */
    suspend fun template(key: String): Outcome<IllnessTemplate?>

    /** Creates the illness for the active person with its metrics in order, in one step, or refuses a repeated name. */
    suspend fun create(
        details: IllnessDetails,
        metrics: List<MetricDetails>,
        templateKey: String?,
    ): Outcome<MetricSave<Unit>>

    /** Saves the details, the metrics' order and their changes in one step (S805), or refuses a repeated name. */
    suspend fun saveEdits(
        illnessId: String,
        details: IllnessDetails,
        metrics: List<EditedMetric>,
    ): Outcome<MetricSave<Unit>>

    suspend fun archive(illnessId: String): Outcome<Unit>

    suspend fun restore(illnessId: String): Outcome<Unit>
}

/** The editor's reads and writes through the repositories of `core:data`. */
@Single
internal class RepositoryIllnessEditorSource(
    private val illnesses: IllnessRepository,
    private val metrics: MetricRepository,
    private val templates: TemplateRepository,
    private val activePerson: ActivePerson,
    private val languageSource: LanguageSource,
) : IllnessEditorSource {
    override fun illness(illnessId: String): Flow<Outcome<StoredIllness?>> =
        combine(illnesses.observe(illnessId), metrics.observeActive(illnessId)) { illness, active ->
            when (illness) {
                is Outcome.Failure -> illness

                is Outcome.Success -> when (active) {
                    is Outcome.Failure -> active
                    is Outcome.Success -> Outcome.Success(illness.value?.let { StoredIllness(it, active.value) })
                }
            }
        }

    override suspend fun template(key: String): Outcome<IllnessTemplate?> =
        when (val offered = templates.templates(languageSource.language.first())) {
            is Outcome.Success -> Outcome.Success(offered.value.firstOrNull { it.key == key })
            is Outcome.Failure -> offered
        }

    override suspend fun create(
        details: IllnessDetails,
        metrics: List<MetricDetails>,
        templateKey: String?,
    ): Outcome<MetricSave<Unit>> = when (val person = activePerson.observe().first()) {
        is Outcome.Failure -> person

        is Outcome.Success -> {
            val personId = person.value?.id
            if (personId == null) {
                Outcome.Failure(AppError.NotFound)
            } else {
                when (val created = illnesses.create(personId, details, metrics, templateKey)) {
                    is Outcome.Failure -> created

                    is Outcome.Success -> Outcome.Success(
                        when (val save = created.value) {
                            is MetricSave.NameTaken -> save
                            is MetricSave.Saved -> MetricSave.Saved(Unit)
                        },
                    )
                }
            }
        }
    }

    override suspend fun saveEdits(
        illnessId: String,
        details: IllnessDetails,
        metrics: List<EditedMetric>,
    ): Outcome<MetricSave<Unit>> = illnesses.saveEdits(illnessId, details, metrics)

    override suspend fun archive(illnessId: String): Outcome<Unit> = illnesses.archive(illnessId)

    override suspend fun restore(illnessId: String): Outcome<Unit> = illnesses.restore(illnessId)
}
