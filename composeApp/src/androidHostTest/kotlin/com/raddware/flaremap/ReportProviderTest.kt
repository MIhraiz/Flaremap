package com.raddware.flaremap

import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The provider serves the report folder's own files, to read, and nothing else (ADR 0008, amended 2026-12-22). */
class ReportProviderTest {
    private val cache = Files.createTempDirectory("cache").toFile()
    private val folder = File(cache, REPORTS_FOLDER).apply { mkdirs() }
    private val report = File(folder, "flaremap-report.txt").apply { writeText("report") }

    @AfterTest
    fun removeCache() {
        cache.deleteRecursively()
    }

    @Test
    fun theReportInItsFolderIsServedToRead() {
        assertEquals(report.canonicalFile, reportFileOf(folder, listOf("flaremap-report.txt"), mode = "r"))
    }

    @Test
    fun everyOtherRequestIsRefused() {
        File(cache, "flaremap.db").writeText("health data")
        File(folder, "inner").mkdirs()

        val refused = listOf(
            listOf("flaremap-report.txt") to "w",
            listOf("flaremap-report.txt") to "rw",
            listOf("..", "flaremap.db") to "r",
            listOf("../flaremap.db") to "r",
            listOf("inner") to "r",
            listOf("missing.txt") to "r",
            emptyList<String>() to "r",
            listOf("inner", "flaremap-report.txt") to "r",
        )

        refused.forEach { (segments, mode) -> assertNull(reportFileOf(folder, segments, mode), "$segments $mode") }
    }
}
