plugins {
    `java-gradle-plugin`
    alias(libs.plugins.kotlinJvm)
}

dependencies {
    // The root build puts these plugins on the classpath; here they are only compiled against.
    compileOnly(artifactOf(libs.plugins.kotlinMultiplatform))
    compileOnly(artifactOf(libs.plugins.androidMultiplatformLibrary))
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
    }
}

fun artifactOf(plugin: Provider<PluginDependency>): Provider<String> =
    plugin.map { "${it.pluginId}:${it.pluginId}.gradle.plugin:${it.version}" }
