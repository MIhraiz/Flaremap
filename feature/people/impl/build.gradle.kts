plugins {
    id("flaremap.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // `peopleStrings(language)` has the app language in its public signature (ADR 0012).
            api(project(":core:localization"))
            implementation(project(":core:common"))
            implementation(project(":core:data"))
            implementation(project(":core:mvi"))
            // The refresh failure is a toast (owner, 2026-12-13).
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
