package com.raddware.flaremap.buildlogic

import org.gradle.api.GradleException

internal fun failOn(violations: List<String>) {
    if (violations.isNotEmpty()) throw GradleException(violations.joinToString(separator = "\n"))
}
