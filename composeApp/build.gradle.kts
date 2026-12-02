plugins {
    id("flaremap.composeApp")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            implementation(project(":core:data"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:logging"))
            implementation(project(":core:mvi"))
            implementation(project(":core:navigation"))
            implementation(project(":feature:demo:api"))
            implementation(project(":feature:demo:impl"))
            implementation(project(":feature:demodetail:api"))
            implementation(project(":feature:demodetail:impl"))
            implementation(libs.androidx.navigation3Ui)
            implementation(libs.androidx.lifecycle.viewmodelNavigation3)
            implementation(libs.androidx.savedstateCompose)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.kotlinx.ioCore)
        }
    }
}
