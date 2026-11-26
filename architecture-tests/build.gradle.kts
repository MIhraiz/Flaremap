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
    // outside build and hidden directories) and the build scripts.
    inputs
        .files(
            fileTree(rootDir) {
                include("**/*.kt", "**/*.gradle.kts")
                exclude("**/.*/**", "**/node_modules/**", "build", "*/build", "*/*/build", "*/*/*/build")
            },
        )
        .withPropertyName("scannedSources")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
