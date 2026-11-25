plugins {
    id("rifq.kmp.library")
    id("rifq.koin")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutinesCore)
        }
    }
}
