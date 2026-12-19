plugins {
    id("flaremap.composeApp")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:analysis"))
            implementation(project(":core:common"))
            implementation(project(":core:data"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:logging"))
            implementation(project(":core:mvi"))
            implementation(project(":core:navigation"))
            implementation(project(":core:platform"))
            implementation(project(":core:toast"))
            // `AppStrings` holds `UiStrings`, every module's strings being one of its properties (ADR 0012).
            implementation(project(":core:ui"))
            implementation(project(":feature:demo:api"))
            implementation(project(":feature:demo:impl"))
            implementation(project(":feature:demodetail:api"))
            implementation(project(":feature:demodetail:impl"))
            implementation(project(":feature:checkin:api"))
            implementation(project(":feature:checkin:impl"))
            implementation(project(":feature:flare:api"))
            implementation(project(":feature:flare:impl"))
            implementation(project(":feature:illnessdetail:api"))
            implementation(project(":feature:illnessdetail:impl"))
            implementation(project(":feature:illnesses:api"))
            implementation(project(":feature:illnesses:impl"))
            implementation(project(":feature:insights:api"))
            implementation(project(":feature:insights:impl"))
            implementation(project(":feature:lock:api"))
            implementation(project(":feature:lock:impl"))
            implementation(project(":feature:meals:api"))
            implementation(project(":feature:meals:impl"))
            implementation(project(":feature:onboarding:api"))
            implementation(project(":feature:onboarding:impl"))
            implementation(project(":feature:people:api"))
            implementation(project(":feature:people:impl"))
            implementation(project(":feature:reminders:api"))
            implementation(project(":feature:reminders:impl"))
            implementation(project(":feature:settings:api"))
            implementation(project(":feature:settings:impl"))
            implementation(project(":feature:sleep:api"))
            implementation(project(":feature:sleep:impl"))
            implementation(project(":feature:today:api"))
            implementation(project(":feature:today:impl"))
            implementation(project(":feature:treatments:api"))
            implementation(project(":feature:treatments:impl"))
            implementation(libs.androidx.navigation3Ui)
            implementation(libs.androidx.lifecycle.viewmodelNavigation3)
            implementation(libs.androidx.savedstateCompose)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.ioCore)
        }
        androidMain.dependencies {
            // The save dialog's answer (P7); `:androidApp` has the same one for its activity.
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.androidx.lifecycle.viewmodel)
        }
        // Outside the tree of `commonTest` (D12), so it does not get this from `:core:testing`.
        named("androidHostTest") {
            dependencies { implementation(libs.kotlinx.coroutinesTest) }
        }
    }
}
