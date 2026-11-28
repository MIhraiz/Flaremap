plugins {
    id("flaremap.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:logging"))
            api(libs.kotlinx.coroutinesTest)
        }
    }
}
