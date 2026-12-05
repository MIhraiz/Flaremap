package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.PhotoCapture
import com.raddware.flaremap.core.platform.PhotoResult
import com.raddware.flaremap.core.platform.PhotoSource

/**
 * [PhotoCapture] for tests. A source in [sources] answers [nextResult] and is recorded; any other answers
 * [PhotoResult.NotAvailable]. Not thread-safe.
 */
public class FakePhotoCapture(override val sources: Set<PhotoSource> = PhotoSource.entries.toSet()) : PhotoCapture {
    private val recorded = mutableListOf<PhotoSource>()

    /** What the next offered source gives. */
    public var nextResult: PhotoResult = PhotoResult.Stored("photo.jpg")

    /** Every source opened so far, oldest first. */
    public val requests: List<PhotoSource> get() = recorded.toList()

    override suspend fun take(source: PhotoSource): PhotoResult {
        if (source !in sources) return PhotoResult.NotAvailable
        recorded += source
        return nextResult
    }
}
