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
            implementation(project(":core:designsystem"))
            // `LocalLifecycleOwner` for the effect collector.
            implementation(libs.androidx.lifecycle.runtimeCompose)
        }
    }
}
