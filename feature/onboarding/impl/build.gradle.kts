plugins {
    id("flaremap.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            implementation(project(":core:data"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:localization"))
            implementation(project(":core:logging"))
            implementation(project(":core:mvi"))
            implementation(project(":core:toast"))
            implementation(project(":core:ui"))
            implementation(libs.kotlinx.coroutinesCore)
        }
        commonTest.dependencies {
            implementation(project(":core:model"))
            implementation(project(":core:testing"))
        }
    }
}
