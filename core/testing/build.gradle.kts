plugins {
    id("flaremap.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:data"))
            api(project(":core:logging"))
            api(project(":core:mvi"))
            api(project(":core:platform"))
            api(libs.kotlinx.coroutinesTest)
        }
    }
}
