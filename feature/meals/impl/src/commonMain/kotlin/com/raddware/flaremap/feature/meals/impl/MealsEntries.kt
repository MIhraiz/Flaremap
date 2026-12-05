package com.raddware.flaremap.feature.meals.impl

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.feature.meals.api.MealRoute
import com.raddware.flaremap.feature.meals.api.MealTagsRoute

/** Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.mealsEntries() {
    entry<MealRoute> { MealsPlaceholder() }
    entry<MealTagsRoute> { MealsPlaceholder() }
}

/** Blank until the feature's screens land; no route reaches it from the UI yet (owner, 2026-12-05). */
@Composable
private fun MealsPlaceholder() {
    AppScaffold {}
}
