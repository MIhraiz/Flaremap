plugins {
    id("flaremap.kmp.library")
    id("flaremap.koin")
    id("flaremap.room")
    id("flaremap.serialization")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:localization"))
            // `Accent` and `IdentityShape` are in the public models (ADR 0001, core:model).
            api(project(":core:model"))
            implementation(project(":core:analysis"))
            implementation(libs.kotlinx.datetime)
            // The app's own data files: copied and deleted when they cannot be opened (ADR 0015).
            implementation(libs.kotlinx.ioCore)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
