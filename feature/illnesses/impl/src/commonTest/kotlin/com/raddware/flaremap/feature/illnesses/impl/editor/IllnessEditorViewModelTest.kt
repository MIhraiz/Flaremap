package com.raddware.flaremap.feature.illnesses.impl.editor

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.EditedMetric
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.impl.FakeIllnessesNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The editor's requests in the hand-back end with its ViewModel, and the Processor uses the key the ViewModel ends. */
class IllnessEditorViewModelTest {
    @Test
    fun clearingTheViewModelEndsTheRequestsOfItsOwnEditorOnly() = runTest {
        val handBack = MetricHandBack(SequentialIdGenerator("key-"))
        val store = ViewModelStore()
        val factory = viewModelFactory {
            initializer {
                IllnessEditorViewModel(
                    IllnessEditorRoute(),
                    NoSource,
                    handBack,
                    FakeIllnessesNavigation(),
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                )
            }
        }
        ViewModelProvider.create(store, factory)[IllnessEditorViewModel::class]
        // The ViewModel took the first editor key; the request of another editor is not its to end.
        val own = handBack.open(MetricRequest("key-1", metricKey = null, details = null))
        val other = handBack.open(MetricRequest("other", metricKey = null, details = null))
        assertNotNull(handBack.request(own))

        store.clear()

        assertNull(handBack.request(own))
        assertEquals("other", handBack.request(other)?.editorKey)
    }
}

/** A source that gives nothing; a blank editor reads none. */
private object NoSource : IllnessEditorSource {
    override fun illness(illnessId: String): Flow<Outcome<StoredIllness?>> = emptyFlow()

    override suspend fun template(key: String): Outcome<IllnessTemplate?> = Outcome.Success(null)

    override suspend fun create(
        details: IllnessDetails,
        metrics: List<MetricDetails>,
        templateKey: String?,
    ): Outcome<MetricSave<Unit>> = Outcome.Success(MetricSave.Saved(Unit))

    override suspend fun saveEdits(
        illnessId: String,
        details: IllnessDetails,
        metrics: List<EditedMetric>,
    ): Outcome<MetricSave<Unit>> = Outcome.Success(MetricSave.Saved(Unit))

    override suspend fun archive(illnessId: String): Outcome<Unit> = Outcome.Success(Unit)

    override suspend fun restore(illnessId: String): Outcome<Unit> = Outcome.Success(Unit)
}
