plugins {
    id("flaremap.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // `settingsStrings(language)` has the app language in its public signature (ADR 0012).
            api(project(":core:localization"))
            implementation(project(":core:common"))
            implementation(project(":core:data"))
            implementation(project(":core:mvi"))
            implementation(project(":core:platform"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:ui"))
            // A setting that did not save is a toast with "Try again" (owner, 2026-12-13, S520).
            implementation(project(":core:toast"))
            // Logs and reports reads the log, the crash record and builds the report.
            implementation(project(":core:logging"))
            implementation(libs.kotlinx.coroutinesCore)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
