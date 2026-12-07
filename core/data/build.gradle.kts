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
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
