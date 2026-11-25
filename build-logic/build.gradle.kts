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
}

gradlePlugin {
    plugins {
        register("checks") {
            id = "rifq.checks"
            implementationClass = "com.raddware.rifq.buildlogic.ChecksPlugin"
        }
        register("kmpLibrary") {
            id = "rifq.kmp.library"
            implementationClass = "com.raddware.rifq.buildlogic.KmpLibraryPlugin"
        }
        register("kmpCompose") {
            id = "rifq.kmp.compose"
            implementationClass = "com.raddware.rifq.buildlogic.KmpComposePlugin"
        }
        register("koin") {
            id = "rifq.koin"
            implementationClass = "com.raddware.rifq.buildlogic.KoinPlugin"
        }
        register("composeApp") {
            id = "rifq.composeApp"
            implementationClass = "com.raddware.rifq.buildlogic.ComposeAppPlugin"
        }
    }
}

fun artifactOf(plugin: Provider<PluginDependency>): Provider<String> =
    plugin.map { "${it.pluginId}:${it.pluginId}.gradle.plugin:${it.version}" }
