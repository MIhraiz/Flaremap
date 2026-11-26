plugins {
    id("flaremap.kmp.library")
    id("flaremap.koin")
    id("flaremap.room")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
