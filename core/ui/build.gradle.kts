plugins {
    id("flaremap.kmp.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // `ScreenPhase` and `ScreenError` are in this module's public signatures.
            api(project(":core:mvi"))
            // `uiStrings(language)` takes the app language (ADR 0012).
            api(project(":core:localization"))
            // `identityOf` takes `core:model`'s accent and shape and gives the design system's identity (ADR 0001).
            api(project(":core:model"))
            api(project(":core:designsystem"))
            // `LocalLifecycleOwner` for the effect collector.
            implementation(libs.androidx.lifecycle.runtimeCompose)
        }
    }
}
