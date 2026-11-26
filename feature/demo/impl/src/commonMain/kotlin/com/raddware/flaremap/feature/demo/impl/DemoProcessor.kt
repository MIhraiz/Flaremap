package com.raddware.flaremap.feature.demo.impl

import com.raddware.flaremap.feature.demo.api.DemoNavigation
import com.raddware.flaremap.feature.demo.impl.sketch.Output
import com.raddware.flaremap.feature.demo.impl.sketch.Processor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.koin.core.annotation.Factory

/** Placeholder: navigates and changes no State, so it emits nothing. */
@Factory
internal class DemoProcessor(private val navigation: DemoNavigation) : Processor<DemoIntent, Nothing, Nothing> {
    override fun process(intent: DemoIntent): Flow<Output<Nothing, Nothing>> = flow {
        when (intent) {
            is DemoIntent.OpenDetail -> navigation.openDetail(intent.itemId)
            DemoIntent.Back -> navigation.back()
        }
    }
}
