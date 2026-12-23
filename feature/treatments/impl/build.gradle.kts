plugins {
    id("flaremap.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // `treatmentsStrings(language)` has the app language in its public signature (ADR 0012).
            api(project(":core:localization"))
            implementation(project(":core:common"))
            implementation(project(":core:data"))
            implementation(project(":core:model"))
            implementation(project(":core:mvi"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:ui"))
            // The list's notices and the undo offer are toasts (owner, 2026-12-13).
            implementation(project(":core:toast"))
            implementation(libs.kotlinx.coroutinesCore)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
