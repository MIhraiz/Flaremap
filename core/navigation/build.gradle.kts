plugins {
    id("rifq.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.androidx.navigation3Runtime)
        }
    }
}
