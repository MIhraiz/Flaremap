plugins {
    id("flaremap.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutinesCore)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
