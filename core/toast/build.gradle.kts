plugins {
    id("flaremap.kmp.compose")
    id("flaremap.koin")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // The toast card, its host and its slots (UI-02: Material is imported only there).
            implementation(project(":core:designsystem"))
            // The toast store's state flow.
            implementation(libs.kotlinx.coroutinesCore)
        }
    }
}
