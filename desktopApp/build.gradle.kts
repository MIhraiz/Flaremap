import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    id("flaremap.checks")
}

dependencies {
    implementation(project(":composeApp"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)
}

compose.desktop {
    application {
        mainClass = "com.raddware.flaremap.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.raddware.flaremap"
            packageVersion = "1.0.0"

            windows {
                iconFile.set(project.file("packaging/flaremap.ico"))
            }
            macOS {
                iconFile.set(project.file("packaging/flaremap.icns"))
            }
            linux {
                iconFile.set(project.file("src/main/resources/flaremap-512.png"))
            }
        }
    }
}
