plugins {
    id("flaremap.kmp.library")
    id("flaremap.serialization")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.androidx.navigation3Runtime)
        }
    }
}
