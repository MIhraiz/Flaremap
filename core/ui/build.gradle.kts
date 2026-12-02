plugins {
    id("flaremap.kmp.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // `ScreenPhase` and `ScreenError` are in this module's public signatures.
            api(project(":core:mvi"))
            implementation(project(":core:designsystem"))
            // `LocalLifecycleOwner` for the effect collector.
            implementation(libs.androidx.lifecycle.runtimeCompose)
        }
    }
}
