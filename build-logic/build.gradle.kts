plugins {
    `java-gradle-plugin`
    alias(libs.plugins.kotlinJvm)
}

dependencies {
    // The root build puts these plugins on the classpath; here they are only compiled against.
    compileOnly(artifactOf(libs.plugins.kotlinMultiplatform))
    compileOnly(artifactOf(libs.plugins.androidMultiplatformLibrary))
    compileOnly(artifactOf(libs.plugins.composeMultiplatform))
    compileOnly(artifactOf(libs.plugins.koinCompiler))
    compileOnly(artifactOf(libs.plugins.detekt))
    compileOnly(artifactOf(libs.plugins.ksp))
    compileOnly(artifactOf(libs.plugins.room3))

    // The pure logic of build tasks, such as the desktop lock's .deb repack (TEST-01 exception, ADR 0013).
    testImplementation(libs.kotlin.testJunit)
}

gradlePlugin {
    plugins {
        register("checks") {
            id = "flaremap.checks"
            implementationClass = "com.raddware.flaremap.buildlogic.ChecksPlugin"
        }
        register("kmpLibrary") {
            id = "flaremap.kmp.library"
            implementationClass = "com.raddware.flaremap.buildlogic.KmpLibraryPlugin"
        }
        register("kmpCompose") {
            id = "flaremap.kmp.compose"
            implementationClass = "com.raddware.flaremap.buildlogic.KmpComposePlugin"
        }
        register("koin") {
            id = "flaremap.koin"
            implementationClass = "com.raddware.flaremap.buildlogic.KoinPlugin"
        }
        register("room") {
            id = "flaremap.room"
            implementationClass = "com.raddware.flaremap.buildlogic.RoomPlugin"
        }
        register("serialization") {
            id = "flaremap.serialization"
            implementationClass = "com.raddware.flaremap.buildlogic.SerializationPlugin"
        }
        register("featureApi") {
            id = "flaremap.feature.api"
            implementationClass = "com.raddware.flaremap.buildlogic.FeatureApiPlugin"
        }
        register("featureImpl") {
            id = "flaremap.feature.impl"
            implementationClass = "com.raddware.flaremap.buildlogic.FeatureImplPlugin"
        }
        register("architectureTests") {
            id = "flaremap.architectureTests"
            implementationClass = "com.raddware.flaremap.buildlogic.ArchitectureTestsPlugin"
        }
        register("composeApp") {
            id = "flaremap.composeApp"
            implementationClass = "com.raddware.flaremap.buildlogic.ComposeAppPlugin"
        }
        register("desktopApp") {
            id = "flaremap.desktopApp"
            implementationClass = "com.raddware.flaremap.buildlogic.DesktopAppPlugin"
        }
    }
}

fun artifactOf(plugin: Provider<PluginDependency>): Provider<String> =
    plugin.map { "${it.pluginId}:${it.pluginId}.gradle.plugin:${it.version}" }
