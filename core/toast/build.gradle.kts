plugins {
    id("flaremap.kmp.compose")
    id("flaremap.koin")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // `Toast` and `toastStrings(language)` carry the app's language types (ADR 0011 amendment, ADR 0012).
            api(project(":core:localization"))
            // The toast card, its host and its slots (UI-02: Material is imported only there).
            implementation(project(":core:designsystem"))
            // The toast store's state flow.
            implementation(libs.kotlinx.coroutinesCore)
        }
    }
}
