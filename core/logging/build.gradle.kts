plugins {
    id("flaremap.kmp.library")
    id("flaremap.koin")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            implementation(libs.kermit)
            implementation(libs.kermit.io)
            implementation(libs.kotlinx.ioCore)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
