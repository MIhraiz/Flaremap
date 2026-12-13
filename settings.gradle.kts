rootProject.name = "Flaremap"

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":androidApp")
include(":architecture-tests")
include(":composeApp")
include(":core:analysis")
include(":core:common")
include(":core:data")
include(":core:designsystem")
include(":core:localization")
include(":core:logging")
include(":core:model")
include(":core:mvi")
include(":core:navigation")
include(":core:platform")
include(":core:testing")
include(":core:toast")
include(":core:ui")
include(":desktopApp")
include(":feature:checkin:api")
include(":feature:checkin:impl")
include(":feature:demo:api")
include(":feature:demo:impl")
include(":feature:demodetail:api")
include(":feature:demodetail:impl")
include(":feature:flare:api")
include(":feature:flare:impl")
include(":feature:illnessdetail:api")
include(":feature:illnessdetail:impl")
include(":feature:illnesses:api")
include(":feature:illnesses:impl")
include(":feature:insights:api")
include(":feature:insights:impl")
include(":feature:lock:api")
include(":feature:lock:impl")
include(":feature:meals:api")
include(":feature:meals:impl")
include(":feature:onboarding:api")
include(":feature:onboarding:impl")
include(":feature:people:api")
include(":feature:people:impl")
include(":feature:reminders:api")
include(":feature:reminders:impl")
include(":feature:settings:api")
include(":feature:settings:impl")
include(":feature:sleep:api")
include(":feature:sleep:impl")
include(":feature:today:api")
include(":feature:today:impl")
include(":feature:treatments:api")
include(":feature:treatments:impl")
