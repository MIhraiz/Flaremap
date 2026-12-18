import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("flaremap.desktopApp")
}

dependencies {
    implementation(project(":composeApp"))
    implementation(project(":core:designsystem"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)
}

compose.desktop {
    application {
        mainClass = "com.raddware.flaremap.MainKt"

        // The project's ProGuard rules, added to Compose's defaults for the release build (S840; the macOS lock's
        // upcall target, ADR 0013).
        buildTypes.release.proguard {
            configurationFiles.from(project.file("proguard-rules.pro"))
        }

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
