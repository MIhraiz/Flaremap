plugins {
    id("flaremap.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            implementation(project(":core:mvi"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:ui"))
            implementation(libs.kotlinx.coroutinesCore)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
