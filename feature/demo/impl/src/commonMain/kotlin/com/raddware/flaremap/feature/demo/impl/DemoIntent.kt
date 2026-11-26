package com.raddware.flaremap.feature.demo.impl

internal sealed interface DemoIntent {
    data class OpenDetail(val itemId: String) : DemoIntent

    data object Back : DemoIntent
}
