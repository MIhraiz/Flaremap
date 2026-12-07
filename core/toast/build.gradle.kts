plugins {
    id("flaremap.kmp.compose")
    id("flaremap.koin")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // The toast store's state flow.
            implementation(libs.kotlinx.coroutinesCore)
        }
    }
}
