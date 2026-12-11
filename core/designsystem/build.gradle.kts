plugins {
    id("flaremap.kmp.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // `AppTheme` takes the language and features read it through `LocalAppLanguage` (ADR 0012).
            api(project(":core:localization"))
            // Not `api`: no other module sees a Material type, so none can use one (UI-02, ADR 0007).
            implementation(libs.compose.material3)
            implementation(libs.compose.material3.adaptive)
            implementation(libs.compose.material3.adaptiveLayout)
            // `rememberAppSceneStrategies()` returns Navigation 3 scene strategies, so callers see that type.
            api(libs.androidx.navigation3Ui)
            // The window size class read by `currentAppWindowSize()`.
            implementation(libs.androidx.windowCore)
            // The upright pill of the identity shapes, `RoundedPolygon.pill` (S144).
            implementation(libs.androidx.graphicsShapes)
        }
        commonTest.dependencies {
            // Test only: the canary that fails once the library's own list-detail scene animates the detail
            // pane (ADR 0004).
            implementation(libs.compose.material3.adaptiveNavigation3)
        }
    }
}
