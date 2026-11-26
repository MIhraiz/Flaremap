plugins {
    alias(libs.plugins.kotlinJvm)
    id("flaremap.checks")
}

dependencies {
    testImplementation(libs.konsist)
    testImplementation(libs.kotlin.testJunit)
}

tasks.test {
    // The tests read these instead of depending on the modules: the Kotlin files Konsist scans (everything
    // outside build and hidden directories), the build scripts and the settings files in build-logic.
    inputs
        .files(
            fileTree(rootDir) {
                include("**/*.kt", "**/*.gradle.kts", "build-logic/*.yml")
                exclude("**/.*/**", "**/node_modules/**", "build", "*/build", "*/*/build", "*/*/*/build")
            },
        )
        .withPropertyName("scannedSources")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
