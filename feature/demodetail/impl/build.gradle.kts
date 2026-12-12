plugins {
    id("flaremap.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // `demoDetailStrings(language)` has the app language in its public signature (ADR 0012).
            api(project(":core:localization"))
            implementation(project(":core:common"))
            implementation(project(":core:mvi"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:ui"))
            implementation(libs.kotlinx.coroutinesCore)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
