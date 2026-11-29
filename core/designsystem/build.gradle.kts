plugins {
    id("flaremap.kmp.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // Not `api`: no other module sees a Material type, so none can use one (UI-02, ADR 0007).
            implementation(libs.compose.material3)
        }
    }
}
