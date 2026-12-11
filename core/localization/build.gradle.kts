plugins {
    id("flaremap.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // LanguageSource exposes a StateFlow.
            api(libs.kotlinx.coroutinesCore)
        }
    }
}
