plugins {
    id("flaremap.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // `checkInStrings(language)` has the app language in its public signature (ADR 0012).
            api(project(":core:localization"))
            implementation(project(":core:common"))
            implementation(project(":core:data"))
            implementation(project(":core:mvi"))
            // A save that fails after the screen was left is told with a toast (MVI-11).
            implementation(project(":core:toast"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:ui"))
            implementation(libs.kotlinx.coroutinesCore)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
