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
include(":core:logging")
include(":core:mvi")
include(":core:navigation")
include(":core:platform")
include(":core:testing")
include(":core:ui")
include(":desktopApp")
include(":feature:demo:api")
include(":feature:demo:impl")
include(":feature:demodetail:api")
include(":feature:demodetail:impl")
