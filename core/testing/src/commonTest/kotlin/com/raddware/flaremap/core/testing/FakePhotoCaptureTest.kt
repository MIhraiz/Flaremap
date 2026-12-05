package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.PhotoResult
import com.raddware.flaremap.core.platform.PhotoSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakePhotoCaptureTest {
    @Test
    fun anOfferedSourceAnswersTheGivenResultAndIsRecorded() = runTest {
        val capture = FakePhotoCapture()
        capture.nextResult = PhotoResult.Stored("a.jpg")

        val result = capture.take(PhotoSource.Camera)

        assertEquals(PhotoResult.Stored("a.jpg"), result)
        assertEquals(listOf(PhotoSource.Camera), capture.requests)
    }

    @Test
    fun aSourceTheDeviceLacksAnswersNotAvailableAndIsNotOpened() = runTest {
        val capture = FakePhotoCapture(sources = setOf(PhotoSource.File))

        val result = capture.take(PhotoSource.Camera)

        assertEquals(PhotoResult.NotAvailable, result)
        assertEquals(emptyList(), capture.requests)
    }
}
