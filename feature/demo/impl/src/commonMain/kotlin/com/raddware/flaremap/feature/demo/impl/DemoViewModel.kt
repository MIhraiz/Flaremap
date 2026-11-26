package com.raddware.flaremap.feature.demo.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raddware.flaremap.core.common.AppDispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** Placeholder until the Store (ADR 0003): hands each intent to the Processor, in order, on the main dispatcher. */
@KoinViewModel
internal class DemoViewModel(private val processor: DemoProcessor, private val dispatchers: AppDispatchers) :
    ViewModel() {
    fun onIntent(intent: DemoIntent) {
        viewModelScope.launch(dispatchers.main) { processor.process(intent).collect() }
    }
}
