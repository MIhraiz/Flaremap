package com.raddware.flaremap.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

private class ForbiddenArtifact(val rule: String, val kind: String, pattern: String) {
    val regex = Regex(pattern, RegexOption.IGNORE_CASE)
}

/** Matched against `group:name` of a library and the id of a plugin. */
private val FORBIDDEN_ARTIFACTS = listOf(
    ForbiddenArtifact("TEST-01", "mocking", """mock|mokkery"""),
    ForbiddenArtifact("UI-04", "icon", """[:.-]icons?\b|font-?awesome"""),
    ForbiddenArtifact(
        "SEC-02",
        "network",
        """^io\.ktor\b|okhttp|retrofit|apollographql|^io\.grpc\b|^com\.android\.volley\b|kittinunf|httpclient|coil-network""",
    ),
    ForbiddenArtifact(
        "SEC-02",
        "reporting",
        """firebase|crashlytics|crashkios|google-services|^io\.sentry\b|bugsnag|datadog|instabug|appcenter|newrelic|^ch\.acra\b""",
    ),
)

/** TEST-01, UI-04 and SEC-02, from every library and plugin in the version catalog. */
@DisableCachingByDefault(because = "Compares a few strings; nothing to cache")
abstract class CheckCatalogTask : DefaultTask() {
    @get:Input
    abstract val artifacts: ListProperty<String>

    @TaskAction
    fun check() {
        val violations = artifacts.get().flatMap { artifact ->
            FORBIDDEN_ARTIFACTS
                .filter { it.regex.containsMatchIn(artifact) }
                .map { "${it.rule}: ${it.kind} artifact $artifact in the version catalog" }
        }
        failOn(violations)
    }
}
