plugins {
    id("flaremap.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.androidx.navigation3Runtime)
        }
    }
}
